package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.ProcessoMovimentacaoRemovidaEvent;
import br.com.juridora.processo.dominio.modelo.Movimentacao;
import br.com.juridora.processo.dominio.modelo.MovimentacaoNaoEncontradaException;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.MovimentacaoRepositorio;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tira uma movimentação da linha do tempo de vez (HU16); a auditoria guarda o que saiu. */
@Service
public class RemoverMovimentacaoCasoDeUso {

	private final ProcessoRepositorio processos;

	private final MovimentacaoRepositorio movimentacoes;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	RemoverMovimentacaoCasoDeUso(ProcessoRepositorio processos, MovimentacaoRepositorio movimentacoes,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.processos = processos;
		this.movimentacoes = movimentacoes;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws MovimentacaoNaoEncontradaException se a movimentação não for do processo
	 * @throws br.com.juridora.processo.dominio.modelo.ProcessoNaoAtivoException se o processo não estiver ativo
	 */
	@Transactional
	public void remover(UUID processoId, UUID movimentacaoId) {
		Processo processo = processos.buscarParaAlterar(processoId).orElseThrow(ProcessoNaoEncontradoException::new);
		Movimentacao movimentacao = movimentacoes.buscar(processoId, movimentacaoId)
				.orElseThrow(MovimentacaoNaoEncontradaException::new);
		processo.removerMovimentacao(movimentacao);
		movimentacoes.excluir(movimentacao);
		eventos.publishEvent(new ProcessoMovimentacaoRemovidaEvent(tenantContext.tenantAtual(), processoId,
				movimentacaoId, Retratos.dadosMovimentacao(movimentacao), tenantContext.usuarioAtual(),
				relogio.instant()));
	}

}
