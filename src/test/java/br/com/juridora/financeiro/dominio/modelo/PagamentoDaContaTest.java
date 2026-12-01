package br.com.juridora.financeiro.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** HU24: pagamentos da conta (RN20, RN21) e o que eles travam. */
class PagamentoDaContaTest {

	private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);
	private static final LocalDate VENCIMENTO = LocalDate.of(2026, 12, 10);

	@Test
	void pagamentoParcialReduzOSaldoEOTotalQuita() {
		ContaReceber conta = conta("1000");

		conta.registrarPagamento(HOJE, Dinheiro.de("300"), FormaPagamento.PIX, HOJE);
		assertThat(conta.saldo()).isEqualTo(Dinheiro.de("700"));
		assertThat(conta.getStatus()).isEqualTo(StatusConta.ABERTA);

		conta.registrarPagamento(HOJE, Dinheiro.de("700"), FormaPagamento.BOLETO, HOJE);
		assertThat(conta.valorPago()).isEqualTo(Dinheiro.de("1000"));
		assertThat(conta.saldo()).isEqualTo(Dinheiro.ZERO);
		assertThat(conta.getStatus()).isEqualTo(StatusConta.PAGA);
		// Paga não fica atrasada.
		assertThat(conta.situacao(VENCIMENTO.plusDays(1))).isEqualTo(StatusConta.PAGA);
	}

	@Test
	void pagamentoAcimaDoSaldoEDadosInvalidosSaoRecusados() {
		ContaPagar conta = new ContaPagar("Fornecedor", "Aluguel", Dinheiro.de("100"), VENCIMENTO);
		conta.registrarPagamento(HOJE, Dinheiro.de("60"), FormaPagamento.PIX, HOJE);

		assertThatThrownBy(() -> conta.registrarPagamento(HOJE, Dinheiro.de("40.01"), FormaPagamento.PIX, HOJE))
				.isInstanceOf(PagamentoAcimaDoSaldoException.class).hasMessageContaining("R$ 40.00");
		assertThatThrownBy(() -> conta.registrarPagamento(HOJE.plusDays(1), Dinheiro.de("1"), FormaPagamento.PIX,
				HOJE)).isInstanceOf(ValidacaoException.class).hasMessage("A data do pagamento não pode ser futura.");
		assertThatThrownBy(() -> conta.registrarPagamento(null, Dinheiro.de("1"), FormaPagamento.PIX, HOJE))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> conta.registrarPagamento(HOJE, Dinheiro.ZERO, FormaPagamento.PIX, HOJE))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> conta.registrarPagamento(HOJE, Dinheiro.de("1"), null, HOJE))
				.isInstanceOf(ValidacaoException.class);
		assertThat(conta.getPagamentos()).hasSize(1);
	}

	@Test
	void pagaOuCanceladaNaoRecebePagamento() {
		ContaReceber paga = conta("10");
		paga.registrarPagamento(HOJE, Dinheiro.de("10"), FormaPagamento.DINHEIRO, HOJE);
		ContaReceber cancelada = conta("10");
		cancelada.cancelar();

		assertThatThrownBy(() -> paga.registrarPagamento(HOJE, Dinheiro.de("1"), FormaPagamento.PIX, HOJE))
				.isInstanceOf(ContaNaoPermitePagamentoException.class).hasMessageContaining("PAGA");
		assertThatThrownBy(() -> cancelada.registrarPagamento(HOJE, Dinheiro.de("1"), FormaPagamento.PIX, HOJE))
				.isInstanceOf(ContaNaoPermitePagamentoException.class).hasMessageContaining("CANCELADA");
		assertThatThrownBy(() -> paga.alterar(paga.getClienteId(), null, "Nova", Dinheiro.de("10"), VENCIMENTO))
				.isInstanceOf(ContaNaoEditavelException.class);
	}

	@Test
	void comPagamentoNaoCancelaNaoSaiENaoBaixaOValorAbaixoDoPago() {
		ContaReceber conta = conta("1000");
		conta.registrarPagamento(HOJE, Dinheiro.de("400"), FormaPagamento.PIX, HOJE);

		assertThatThrownBy(conta::cancelar).isInstanceOf(ContaComPagamentosException.class)
				.hasMessageContaining("Estorne");
		assertThatThrownBy(conta::exigirSemPagamentos).isInstanceOf(ContaComPagamentosException.class);
		assertThatThrownBy(() -> conta.alterar(conta.getClienteId(), null, "Parcela", Dinheiro.de("399.99"),
				VENCIMENTO)).isInstanceOf(ContaComPagamentosException.class).hasMessageContaining("R$ 400.00");
		assertThat(conta.getValor()).isEqualTo(Dinheiro.de("1000"));

		// Baixar o valor até o que já foi pago quita a conta (RN20).
		assertThat(conta.alterar(conta.getClienteId(), null, "Parcela", Dinheiro.de("400"), VENCIMENTO)).isTrue();
		assertThat(conta.getStatus()).isEqualTo(StatusConta.PAGA);
	}

	@Test
	void estornoTiraOPagamentoEDevolveAPagaAAberta() {
		ContaReceber conta = conta("100");
		Pagamento primeiro = comId(conta.registrarPagamento(HOJE.minusDays(2), Dinheiro.de("40"), FormaPagamento.PIX,
				HOJE));
		Pagamento segundo = comId(conta.registrarPagamento(HOJE, Dinheiro.de("60"), FormaPagamento.PIX, HOJE));
		assertThat(conta.getPagamentos()).containsExactly(primeiro, segundo);
		assertThat(conta.getStatus()).isEqualTo(StatusConta.PAGA);

		assertThat(conta.estornarPagamento(segundo.getId())).isSameAs(segundo);

		assertThat(conta.getStatus()).isEqualTo(StatusConta.ABERTA);
		assertThat(conta.saldo()).isEqualTo(Dinheiro.de("60"));
		assertThatThrownBy(() -> conta.estornarPagamento(UUID.randomUUID()))
				.isInstanceOf(PagamentoNaoEncontradoException.class);
		assertThatThrownBy(() -> conta.estornarPagamento(segundo.getId()))
				.isInstanceOf(PagamentoNaoEncontradoException.class);
	}

	private static ContaReceber conta(String valor) {
		return new ContaReceber(UUID.randomUUID(), null, "Parcela", Dinheiro.de(valor), VENCIMENTO);
	}

	private static Pagamento comId(Pagamento pagamento) {
		ReflectionTestUtils.setField(pagamento, "id", UUID.randomUUID());
		return pagamento;
	}

}
