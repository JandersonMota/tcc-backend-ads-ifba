package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.DadosPrazo;
import br.com.juridora.processo.ProcessoPrazoAlteradoEvent;
import br.com.juridora.processo.ProcessoPrazoRegistradoEvent;
import br.com.juridora.processo.ProcessoPrazoRemovidoEvent;
import br.com.juridora.processo.ProcessoPrazoStatusAlteradoEvent;
import br.com.juridora.processo.aplicacao.comando.SalvarPrazoComando;
import br.com.juridora.processo.aplicacao.consulta.DadosDoPrazo;
import br.com.juridora.processo.dominio.modelo.AcaoDoPrazo;
import br.com.juridora.processo.dominio.modelo.Prazo;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.modelo.StatusPrazo;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Prazos do processo (HU27, RF16): agendar, editar, cumprir, cancelar, reabrir e remover. Cada
 * operação trava o processo ({@code FOR UPDATE}) e publica o evento da auditoria só quando algo
 * muda.
 */
@Service
public class PrazosDoProcessoCasoDeUso {

	private final ProcessoRepositorio processos;

	private final ConferenciaDoResponsavel conferencia;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	PrazosDoProcessoCasoDeUso(ProcessoRepositorio processos, ConferenciaDoResponsavel conferencia,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.processos = processos;
		this.conferencia = conferencia;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws br.com.juridora.processo.dominio.modelo.ProcessoNaoAtivoException se o processo estiver suspenso ou desativado
	 * @throws ResponsavelNaoVinculavelException se o responsável não existir ou estiver desativado
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 */
	@Transactional
	public DadosDoPrazo registrar(UUID processoId, SalvarPrazoComando comando) {
		Processo processo = travar(processoId);
		UUID responsavel = conferencia.responsavel(comando.responsavelId(), null);
		Prazo prazo = processo.registrarPrazo(comando.descricao(), responsavel, comando.dataInicio(),
				comando.dataFim(), comando.prioridade());
		processos.atualizar(processo);
		eventos.publishEvent(new ProcessoPrazoRegistradoEvent(tenantContext.tenantAtual(), processoId, prazo.getId(),
				Retratos.dadosPrazo(prazo), tenantContext.usuarioAtual(), relogio.instant()));
		return DadosDoPrazo.de(prazo, Retratos.hoje(relogio));
	}

	/**
	 * Substitui os dados de um prazo pendente; salvar os mesmos dados não gera evento.
	 *
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws br.com.juridora.processo.dominio.modelo.PrazoNaoEncontradoException se o prazo não for do processo
	 * @throws br.com.juridora.processo.dominio.modelo.ProcessoNaoAtivoException se o processo estiver suspenso ou desativado
	 * @throws br.com.juridora.processo.dominio.modelo.CompromissoFinalizadoException se o prazo estiver cumprido ou cancelado
	 * @throws ResponsavelNaoVinculavelException se o responsável novo não existir ou estiver desativado
	 */
	@Transactional
	public DadosDoPrazo alterar(UUID processoId, UUID prazoId, SalvarPrazoComando comando) {
		Processo processo = travar(processoId);
		Prazo prazo = processo.prazo(prazoId);
		DadosPrazo anteriores = Retratos.dadosPrazo(prazo);
		UUID responsavel = conferencia.responsavel(comando.responsavelId(), prazo.getResponsavelId());
		if (processo.alterarPrazo(prazoId, comando.descricao(), responsavel, comando.dataInicio(), comando.dataFim(),
				comando.prioridade())) {
			processos.atualizar(processo);
			eventos.publishEvent(new ProcessoPrazoAlteradoEvent(tenantContext.tenantAtual(), processoId, prazoId,
					anteriores, Retratos.dadosPrazo(prazo), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDoPrazo.de(prazo, Retratos.hoje(relogio));
	}

	/**
	 * Cumpre, cancela ou reabre o prazo; a ação cujo destino já é o status atual não muda nada.
	 *
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws br.com.juridora.processo.dominio.modelo.PrazoNaoEncontradoException se o prazo não for do processo
	 * @throws br.com.juridora.processo.dominio.modelo.ProcessoNaoAtivoException se reabrir em processo suspenso ou desativado
	 * @throws br.com.juridora.processo.dominio.modelo.TransicaoDeCompromissoInvalidaException se a ação não partir do status atual
	 */
	@Transactional
	public DadosDoPrazo mudarStatus(UUID processoId, UUID prazoId, AcaoDoPrazo acao) {
		Processo processo = travar(processoId);
		Prazo prazo = processo.prazo(prazoId);
		StatusPrazo anterior = prazo.getStatus();
		if (processo.mudarStatusDoPrazo(prazoId, acao)) {
			processos.atualizar(processo);
			eventos.publishEvent(new ProcessoPrazoStatusAlteradoEvent(tenantContext.tenantAtual(), processoId, prazoId,
					anterior.name(), prazo.getStatus().name(), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDoPrazo.de(prazo, Retratos.hoje(relogio));
	}

	/**
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws br.com.juridora.processo.dominio.modelo.PrazoNaoEncontradoException se o prazo não for do processo
	 */
	@Transactional
	public void remover(UUID processoId, UUID prazoId) {
		Processo processo = travar(processoId);
		Prazo prazo = processo.removerPrazo(prazoId);
		processos.atualizar(processo);
		eventos.publishEvent(new ProcessoPrazoRemovidoEvent(tenantContext.tenantAtual(), processoId, prazoId,
				Retratos.dadosPrazo(prazo), tenantContext.usuarioAtual(), relogio.instant()));
	}

	private Processo travar(UUID processoId) {
		return processos.buscarParaAlterar(processoId).orElseThrow(ProcessoNaoEncontradoException::new);
	}

}
