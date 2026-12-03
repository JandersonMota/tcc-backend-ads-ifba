package br.com.juridora.portabilidade.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import br.com.juridora.compartilhado.armazenamento.ArmazenamentoDeArquivos;
import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.portabilidade.ArquivoDePortabilidadeBaixadoEvent;
import br.com.juridora.portabilidade.PortabilidadeSolicitadaEvent;
import br.com.juridora.portabilidade.dominio.ArquivoExpiradoException;
import br.com.juridora.portabilidade.dominio.ArquivoIndisponivelException;
import br.com.juridora.portabilidade.dominio.FormatoDosDados;
import br.com.juridora.portabilidade.dominio.PortabilidadeEmAndamentoException;
import br.com.juridora.portabilidade.dominio.SolicitacaoDePortabilidade;
import br.com.juridora.portabilidade.dominio.SolicitacaoNaoEncontradaException;
import br.com.juridora.portabilidade.dominio.SolicitacaoRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backup e exportação dos dados do escritório (HU35, RF38, RF39; decisões do autor em 03/12/2026:
 * geração assíncrona, backup em JSON e exportação em CSV ou JSON, sem restauração). Só o
 * proprietário chama (RN04, conferido no controller). O pedido volta na hora, {@code PENDENTE}; o
 * pacote é gerado depois do commit ({@link GerarPacoteServico}) e fica 7 dias para baixar. Uma
 * solicitação em andamento por escritório.
 */
@Service
public class PortabilidadeServico {

	private static final Logger log = LoggerFactory.getLogger(PortabilidadeServico.class);

	private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

	private final SolicitacaoRepositorio solicitacoes;

	private final ArmazenamentoDeArquivos armazenamento;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	PortabilidadeServico(SolicitacaoRepositorio solicitacoes, ArmazenamentoDeArquivos armazenamento,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.solicitacoes = solicitacoes;
		this.armazenamento = armazenamento;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/** @throws PortabilidadeEmAndamentoException se já houver uma sendo gerada */
	@Transactional
	public DadosDaSolicitacao solicitarBackup() {
		return solicitar(SolicitacaoDePortabilidade.backup());
	}

	/**
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException sem conjunto ou formato
	 * @throws PortabilidadeEmAndamentoException se já houver uma sendo gerada
	 */
	@Transactional
	public DadosDaSolicitacao solicitarExportacao(Collection<ConjuntoDeDados> conjuntos, FormatoDosDados formato) {
		return solicitar(SolicitacaoDePortabilidade.exportacao(conjuntos, formato));
	}

	@Transactional(readOnly = true)
	public Page<DadosDaSolicitacao> listar(Pageable pagina) {
		return solicitacoes.listar(pagina).map(DadosDaSolicitacao::de);
	}

	/** @throws SolicitacaoNaoEncontradaException se não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public DadosDaSolicitacao buscar(UUID id) {
		return DadosDaSolicitacao.de(solicitacoes.buscar(id).orElseThrow(SolicitacaoNaoEncontradaException::new));
	}

	/**
	 * Abre o pacote para baixar e registra quem baixou (auditoria). Transação de escrita: o evento entra no
	 * Event Publication Registry.
	 *
	 * @throws SolicitacaoNaoEncontradaException se não existir ou for de outro escritório
	 * @throws ArquivoIndisponivelException      se ainda estiver sendo gerado ou tiver falhado
	 * @throws ArquivoExpiradoException          se o prazo de 7 dias tiver passado
	 */
	@Transactional
	public ArquivoDaSolicitacao baixar(UUID id) {
		SolicitacaoDePortabilidade solicitacao = solicitacoes.buscar(id)
				.orElseThrow(SolicitacaoNaoEncontradaException::new);
		if (solicitacao.expirada(relogio.instant())) {
			throw new ArquivoExpiradoException();
		}
		if (!solicitacao.disponivel(relogio.instant())) {
			throw new ArquivoIndisponivelException();
		}
		String nome = "juridora-" + solicitacao.getTipo().name().toLowerCase() + "-"
				+ LocalDate.ofInstant(solicitacao.getConcluidaEm(), FUSO) + ".zip";
		eventos.publishEvent(new ArquivoDePortabilidadeBaixadoEvent(tenantContext.tenantAtual(), id,
				solicitacao.getTipo().name(), tenantContext.usuarioAtual(), relogio.instant()));
		return new ArquivoDaSolicitacao(DadosDaSolicitacao.de(solicitacao), nome,
				armazenamento.abrir(solicitacao.getChaveArmazenamento()));
	}

	/**
	 * Manutenção de todos os escritórios (rotina agendada, sem tenant): expira os arquivos vencidos,
	 * apagando-os do armazenamento, e dá como falhas as solicitações paradas.
	 */
	public void encerrarVencidasEParadas() {
		List<String> chaves = solicitacoes.encerrarVencidasEParadas();
		for (String chave : chaves) {
			try {
				armazenamento.remover(chave);
			}
			catch (RuntimeException excecao) {
				log.warn("Arquivo de portabilidade expirado não foi apagado do armazenamento: {}", chave, excecao);
			}
		}
		if (!chaves.isEmpty()) {
			log.info("{} arquivos de backup ou exportação expirados apagados", chaves.size());
		}
	}

	private DadosDaSolicitacao solicitar(SolicitacaoDePortabilidade nova) {
		if (solicitacoes.existeEmAndamento()) {
			throw new PortabilidadeEmAndamentoException();
		}
		SolicitacaoDePortabilidade solicitacao = solicitacoes.adicionar(nova);
		eventos.publishEvent(new PortabilidadeSolicitadaEvent(tenantContext.tenantAtual(), solicitacao.getId(),
				solicitacao.getTipo().name(), solicitacao.getFormato().name(),
				solicitacao.getConjuntos().stream().map(Enum::name).toList(), tenantContext.usuarioAtual(),
				relogio.instant()));
		return DadosDaSolicitacao.de(solicitacao);
	}

}
