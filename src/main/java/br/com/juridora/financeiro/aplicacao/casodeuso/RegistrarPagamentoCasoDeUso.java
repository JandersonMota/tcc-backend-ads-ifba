package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.PagamentoRegistradoEvent;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.aplicacao.comando.RegistrarPagamentoComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoPagamento;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoEncontradaException;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoPermitePagamentoException;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import br.com.juridora.financeiro.dominio.modelo.Despesa;
import br.com.juridora.financeiro.dominio.modelo.Pagamento;
import br.com.juridora.financeiro.dominio.modelo.PagamentoAcimaDoSaldoException;
import br.com.juridora.financeiro.dominio.modelo.Receita;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.LancamentoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registra o pagamento (baixa) de uma conta (HU24, RF30): parcial ou total, até o saldo (RN20).
 * Quando os pagamentos somam o valor, a conta passa a {@code PAGA}. O recebimento de uma conta a
 * receber gera uma receita; o pagamento de uma conta a pagar, uma despesa (RN19), na mesma
 * transação. A conta é travada ({@code FOR UPDATE}), para dois pagamentos simultâneos não
 * passarem do saldo.
 */
@Service
public class RegistrarPagamentoCasoDeUso {

	private final ContaReceberRepositorio contasReceber;

	private final ContaPagarRepositorio contasPagar;

	private final LancamentoRepositorio lancamentos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	RegistrarPagamentoCasoDeUso(ContaReceberRepositorio contasReceber, ContaPagarRepositorio contasPagar,
			LancamentoRepositorio lancamentos, TenantContext tenantContext, ApplicationEventPublisher eventos,
			Clock relogio) {
		this.contasReceber = contasReceber;
		this.contasPagar = contasPagar;
		this.lancamentos = lancamentos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ContaNaoEncontradaException se a conta não existir ou for de outro escritório
	 * @throws ContaNaoPermitePagamentoException se a conta estiver paga ou cancelada (RN21)
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se a data for futura ou algum dado faltar
	 * @throws PagamentoAcimaDoSaldoException se o valor passar do saldo (RN20)
	 */
	@Transactional
	public DadosDoPagamento registrarNaContaReceber(UUID contaId, RegistrarPagamentoComando comando) {
		ContaReceber conta = contasReceber.buscarParaAlterar(contaId).orElseThrow(ContaNaoEncontradaException::new);
		Pagamento pagamento = registrar(conta, comando);
		contasReceber.gravar(conta);
		lancamentos.gravar(Receita.doRecebimento(conta, pagamento));
		publicar(conta, TipoConta.RECEBER, pagamento);
		return DadosDoPagamento.de(contaId, pagamento);
	}

	/**
	 * @throws ContaNaoEncontradaException se a conta não existir ou for de outro escritório
	 * @throws ContaNaoPermitePagamentoException se a conta estiver paga ou cancelada (RN21)
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se a data for futura ou algum dado faltar
	 * @throws PagamentoAcimaDoSaldoException se o valor passar do saldo (RN20)
	 */
	@Transactional
	public DadosDoPagamento registrarNaContaPagar(UUID contaId, RegistrarPagamentoComando comando) {
		ContaPagar conta = contasPagar.buscarParaAlterar(contaId).orElseThrow(ContaNaoEncontradaException::new);
		Pagamento pagamento = registrar(conta, comando);
		contasPagar.gravar(conta);
		lancamentos.gravar(Despesa.doPagamento(conta, pagamento));
		publicar(conta, TipoConta.PAGAR, pagamento);
		return DadosDoPagamento.de(contaId, pagamento);
	}

	private Pagamento registrar(Conta conta, RegistrarPagamentoComando comando) {
		return conta.registrarPagamento(comando.data(), Valores.dinheiro(comando.valor(), "do pagamento"),
				comando.forma(), Conta.hoje(relogio));
	}

	private void publicar(Conta conta, TipoConta tipo, Pagamento pagamento) {
		eventos.publishEvent(new PagamentoRegistradoEvent(tenantContext.tenantAtual(), conta.getId(), tipo,
				Retratos.dados(pagamento, conta), tenantContext.usuarioAtual(), relogio.instant()));
	}

}
