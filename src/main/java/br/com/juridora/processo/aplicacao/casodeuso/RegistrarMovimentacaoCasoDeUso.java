package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.ProcessoMovimentacaoRegistradaEvent;
import br.com.juridora.processo.aplicacao.comando.SalvarMovimentacaoComando;
import br.com.juridora.processo.aplicacao.consulta.DadosDaMovimentacao;
import br.com.juridora.processo.dominio.modelo.Movimentacao;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.MovimentacaoRepositorio;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registra uma movimentação manual na linha do tempo do processo (HU16, RF15, RN14). O processo
 * fica travado até o fim da transação, para não ser suspenso ou desativado no meio do registro.
 */
@Service
public class RegistrarMovimentacaoCasoDeUso {

	private final ProcessoRepositorio processos;

	private final MovimentacaoRepositorio movimentacoes;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	RegistrarMovimentacaoCasoDeUso(ProcessoRepositorio processos, MovimentacaoRepositorio movimentacoes,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.processos = processos;
		this.movimentacoes = movimentacoes;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws br.com.juridora.processo.dominio.modelo.ProcessoNaoAtivoException se o processo não estiver ativo
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se a data ou a descrição for inválida
	 */
	@Transactional
	public DadosDaMovimentacao registrar(UUID processoId, SalvarMovimentacaoComando comando) {
		Processo processo = processos.buscarParaAlterar(processoId).orElseThrow(ProcessoNaoEncontradoException::new);
		Movimentacao movimentacao = movimentacoes.gravar(
				processo.registrarMovimentacao(comando.data(), comando.descricao(), Retratos.hoje(relogio)));
		eventos.publishEvent(new ProcessoMovimentacaoRegistradaEvent(tenantContext.tenantAtual(), processoId,
				movimentacao.getId(), Retratos.dadosMovimentacao(movimentacao), tenantContext.usuarioAtual(),
				relogio.instant()));
		return DadosDaMovimentacao.de(movimentacao);
	}

}
