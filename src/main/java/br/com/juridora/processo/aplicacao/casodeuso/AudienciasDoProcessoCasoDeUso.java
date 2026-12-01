package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.DadosAudiencia;
import br.com.juridora.processo.ProcessoAudienciaAgendadaEvent;
import br.com.juridora.processo.ProcessoAudienciaAlteradaEvent;
import br.com.juridora.processo.ProcessoAudienciaRemovidaEvent;
import br.com.juridora.processo.ProcessoAudienciaStatusAlteradoEvent;
import br.com.juridora.processo.aplicacao.comando.SalvarAudienciaComando;
import br.com.juridora.processo.aplicacao.consulta.DadosDaAudiencia;
import br.com.juridora.processo.dominio.modelo.AcaoDaAudiencia;
import br.com.juridora.processo.dominio.modelo.Audiencia;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.modelo.StatusAudiencia;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Audiências do processo (HU27, RF17): agendar, editar (redesignar), realizar, cancelar, reabrir e
 * remover. Cada operação trava o processo ({@code FOR UPDATE}) e publica o evento da auditoria só
 * quando algo muda.
 */
@Service
public class AudienciasDoProcessoCasoDeUso {

	private final ProcessoRepositorio processos;

	private final ConferenciaDoResponsavel conferencia;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	AudienciasDoProcessoCasoDeUso(ProcessoRepositorio processos, ConferenciaDoResponsavel conferencia,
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
	public DadosDaAudiencia agendar(UUID processoId, SalvarAudienciaComando comando) {
		Processo processo = travar(processoId);
		UUID responsavel = conferencia.responsavel(comando.responsavelId(), null);
		Audiencia audiencia = processo.agendarAudiencia(comando.tipo(), comando.dataHora(), comando.local(),
				responsavel, comando.observacoes());
		processos.atualizar(processo);
		eventos.publishEvent(new ProcessoAudienciaAgendadaEvent(tenantContext.tenantAtual(), processoId,
				audiencia.getId(), Retratos.dadosAudiencia(audiencia), tenantContext.usuarioAtual(), relogio.instant()));
		return DadosDaAudiencia.de(audiencia);
	}

	/**
	 * Substitui os dados de uma audiência agendada; salvar os mesmos dados não gera evento.
	 *
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws br.com.juridora.processo.dominio.modelo.AudienciaNaoEncontradaException se a audiência não for do processo
	 * @throws br.com.juridora.processo.dominio.modelo.ProcessoNaoAtivoException se o processo estiver suspenso ou desativado
	 * @throws br.com.juridora.processo.dominio.modelo.CompromissoFinalizadoException se a audiência estiver realizada ou cancelada
	 * @throws ResponsavelNaoVinculavelException se o responsável novo não existir ou estiver desativado
	 */
	@Transactional
	public DadosDaAudiencia alterar(UUID processoId, UUID audienciaId, SalvarAudienciaComando comando) {
		Processo processo = travar(processoId);
		Audiencia audiencia = processo.audiencia(audienciaId);
		DadosAudiencia anteriores = Retratos.dadosAudiencia(audiencia);
		UUID responsavel = conferencia.responsavel(comando.responsavelId(), audiencia.getResponsavelId());
		if (processo.alterarAudiencia(audienciaId, comando.tipo(), comando.dataHora(), comando.local(), responsavel,
				comando.observacoes())) {
			processos.atualizar(processo);
			eventos.publishEvent(new ProcessoAudienciaAlteradaEvent(tenantContext.tenantAtual(), processoId,
					audienciaId, anteriores, Retratos.dadosAudiencia(audiencia), tenantContext.usuarioAtual(),
					relogio.instant()));
		}
		return DadosDaAudiencia.de(audiencia);
	}

	/**
	 * Realiza, cancela ou reabre a audiência; a ação cujo destino já é o status atual não muda nada.
	 *
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws br.com.juridora.processo.dominio.modelo.AudienciaNaoEncontradaException se a audiência não for do processo
	 * @throws br.com.juridora.processo.dominio.modelo.ProcessoNaoAtivoException se reabrir em processo suspenso ou desativado
	 * @throws br.com.juridora.processo.dominio.modelo.TransicaoDeCompromissoInvalidaException se a ação não partir do status atual ou a audiência ainda não aconteceu
	 */
	@Transactional
	public DadosDaAudiencia mudarStatus(UUID processoId, UUID audienciaId, AcaoDaAudiencia acao) {
		Processo processo = travar(processoId);
		Audiencia audiencia = processo.audiencia(audienciaId);
		StatusAudiencia anterior = audiencia.getStatus();
		if (processo.mudarStatusDaAudiencia(audienciaId, acao, relogio.instant())) {
			processos.atualizar(processo);
			eventos.publishEvent(new ProcessoAudienciaStatusAlteradoEvent(tenantContext.tenantAtual(), processoId,
					audienciaId, anterior.name(), audiencia.getStatus().name(), tenantContext.usuarioAtual(),
					relogio.instant()));
		}
		return DadosDaAudiencia.de(audiencia);
	}

	/**
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws br.com.juridora.processo.dominio.modelo.AudienciaNaoEncontradaException se a audiência não for do processo
	 */
	@Transactional
	public void remover(UUID processoId, UUID audienciaId) {
		Processo processo = travar(processoId);
		Audiencia audiencia = processo.removerAudiencia(audienciaId);
		processos.atualizar(processo);
		eventos.publishEvent(new ProcessoAudienciaRemovidaEvent(tenantContext.tenantAtual(), processoId, audienciaId,
				Retratos.dadosAudiencia(audiencia), tenantContext.usuarioAtual(), relogio.instant()));
	}

	private Processo travar(UUID processoId) {
		return processos.buscarParaAlterar(processoId).orElseThrow(ProcessoNaoEncontradoException::new);
	}

}
