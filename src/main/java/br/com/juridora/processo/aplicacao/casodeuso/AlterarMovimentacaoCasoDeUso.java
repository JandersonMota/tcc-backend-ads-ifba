package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.DadosMovimentacao;
import br.com.juridora.processo.ProcessoMovimentacaoAlteradaEvent;
import br.com.juridora.processo.aplicacao.comando.SalvarMovimentacaoComando;
import br.com.juridora.processo.aplicacao.consulta.DadosDaMovimentacao;
import br.com.juridora.processo.dominio.modelo.Movimentacao;
import br.com.juridora.processo.dominio.modelo.MovimentacaoNaoEncontradaException;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.MovimentacaoRepositorio;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Corrige a data e a descrição de uma movimentação (HU16), substituindo as duas. Mesmas regras do
 * registro; sem mudança, não grava nem gera evento.
 */
@Service
public class AlterarMovimentacaoCasoDeUso {

	private final ProcessoRepositorio processos;

	private final MovimentacaoRepositorio movimentacoes;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	AlterarMovimentacaoCasoDeUso(ProcessoRepositorio processos, MovimentacaoRepositorio movimentacoes,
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
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se a data ou a descrição for inválida
	 */
	@Transactional
	public DadosDaMovimentacao alterar(UUID processoId, UUID movimentacaoId, SalvarMovimentacaoComando comando) {
		Processo processo = processos.buscarParaAlterar(processoId).orElseThrow(ProcessoNaoEncontradoException::new);
		Movimentacao movimentacao = movimentacoes.buscar(processoId, movimentacaoId)
				.orElseThrow(MovimentacaoNaoEncontradaException::new);
		DadosMovimentacao anteriores = Retratos.dadosMovimentacao(movimentacao);
		if (processo.alterarMovimentacao(movimentacao, comando.data(), comando.descricao(), Retratos.hoje(relogio))) {
			movimentacao = movimentacoes.gravar(movimentacao);
			eventos.publishEvent(new ProcessoMovimentacaoAlteradaEvent(tenantContext.tenantAtual(), processoId,
					movimentacaoId, anteriores, Retratos.dadosMovimentacao(movimentacao),
					tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDaMovimentacao.de(movimentacao);
	}

}
