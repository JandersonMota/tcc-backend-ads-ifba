package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.DadosCadastraisProcesso;
import br.com.juridora.processo.ProcessoAlteradoEvent;
import br.com.juridora.processo.aplicacao.comando.SalvarProcessoComando;
import br.com.juridora.processo.aplicacao.consulta.DadosProcesso;
import br.com.juridora.processo.aplicacao.consulta.MontagemDosProcessos;
import br.com.juridora.processo.dominio.modelo.NumeroCnj;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Substitui os dados de um processo (HU14), em qualquer status; o status não muda aqui. */
@Service
public class AlterarProcessoCasoDeUso {

	private final ProcessoRepositorio processos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	private final MontagemDosProcessos montagem;

	AlterarProcessoCasoDeUso(ProcessoRepositorio processos, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio, MontagemDosProcessos montagem) {
		this.processos = processos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
		this.montagem = montagem;
	}

	/**
	 * Salvar os mesmos dados não gera evento.
	 *
	 * @throws ProcessoNaoEncontradoException se não existir ou for de outro escritório
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws br.com.juridora.processo.dominio.modelo.NumeroCnjJaCadastradoException se o número novo já existir no escritório
	 */
	@Transactional
	public DadosProcesso alterar(UUID id, SalvarProcessoComando comando) {
		Processo processo = processos.buscar(id).orElseThrow(ProcessoNaoEncontradoException::new);
		DadosCadastraisProcesso anteriores = Retratos.dadosCadastrais(processo);
		processo.alterar(NumeroCnj.de(comando.numeroCnj()), comando.comarca(), comando.vara(), comando.classe(),
				comando.assunto(), comando.valorCausa(), comando.dataDistribuicao(), Retratos.hoje(relogio));
		Processo atualizado = processos.atualizar(processo);
		DadosCadastraisProcesso atuais = Retratos.dadosCadastrais(atualizado);
		if (!anteriores.equals(atuais)) {
			eventos.publishEvent(new ProcessoAlteradoEvent(tenantContext.tenantAtual(), id, anteriores, atuais,
					tenantContext.usuarioAtual(), relogio.instant()));
		}
		return montagem.dados(atualizado);
	}

}
