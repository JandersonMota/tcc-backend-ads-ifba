package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.PagamentoEstornadoEvent;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoEncontradaException;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import br.com.juridora.financeiro.dominio.modelo.Pagamento;
import br.com.juridora.financeiro.dominio.modelo.PagamentoNaoEncontradoException;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Desfaz um pagamento registrado por engano (HU24, decisão do autor em 01/12/2026): o pagamento sai
 * da conta, a receita ou a despesa dele sai junto (no banco, {@code ON DELETE CASCADE}) e a conta
 * paga volta a {@code ABERTA}. A auditoria guarda o que ele tinha.
 */
@Service
public class EstornarPagamentoCasoDeUso {

	private final ContaReceberRepositorio contasReceber;

	private final ContaPagarRepositorio contasPagar;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	EstornarPagamentoCasoDeUso(ContaReceberRepositorio contasReceber, ContaPagarRepositorio contasPagar,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.contasReceber = contasReceber;
		this.contasPagar = contasPagar;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ContaNaoEncontradaException se a conta não existir ou for de outro escritório
	 * @throws PagamentoNaoEncontradoException se o pagamento não for desta conta
	 */
	@Transactional
	public void estornarDaContaReceber(UUID contaId, UUID pagamentoId) {
		ContaReceber conta = contasReceber.buscarParaAlterar(contaId).orElseThrow(ContaNaoEncontradaException::new);
		Pagamento pagamento = conta.estornarPagamento(pagamentoId);
		contasReceber.gravar(conta);
		publicar(conta, TipoConta.RECEBER, pagamento);
	}

	/**
	 * @throws ContaNaoEncontradaException se a conta não existir ou for de outro escritório
	 * @throws PagamentoNaoEncontradoException se o pagamento não for desta conta
	 */
	@Transactional
	public void estornarDaContaPagar(UUID contaId, UUID pagamentoId) {
		ContaPagar conta = contasPagar.buscarParaAlterar(contaId).orElseThrow(ContaNaoEncontradaException::new);
		Pagamento pagamento = conta.estornarPagamento(pagamentoId);
		contasPagar.gravar(conta);
		publicar(conta, TipoConta.PAGAR, pagamento);
	}

	private void publicar(Conta conta, TipoConta tipo, Pagamento pagamento) {
		eventos.publishEvent(new PagamentoEstornadoEvent(tenantContext.tenantAtual(), conta.getId(), tipo,
				Retratos.dados(pagamento, conta), tenantContext.usuarioAtual(), relogio.instant()));
	}

}
