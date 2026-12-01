package br.com.juridora.financeiro.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.Test;

/** HU23: regras das contas a receber e a pagar (RN18, RN21). */
class ContaTest {

	private static final UUID CLIENTE = UUID.randomUUID();
	private static final LocalDate VENCIMENTO = LocalDate.of(2026, 12, 10);

	@Test
	void contaAReceberNasceAbertaComDadosLimpos() {
		UUID honorario = UUID.randomUUID();
		ContaReceber conta = new ContaReceber(CLIENTE, honorario, "  Parcela 1/3 ", Dinheiro.de("1500"), VENCIMENTO);

		assertThat(conta.getClienteId()).isEqualTo(CLIENTE);
		assertThat(conta.getHonorarioId()).isEqualTo(honorario);
		assertThat(conta.getDescricao()).isEqualTo("Parcela 1/3");
		assertThat(conta.getValor()).isEqualTo(Dinheiro.de("1500.00"));
		assertThat(conta.getStatus()).isEqualTo(StatusConta.ABERTA);
	}

	@Test
	void contaAPagarNasceAbertaComFornecedor() {
		ContaPagar conta = new ContaPagar(" Imobiliária ", "Aluguel", Dinheiro.de("2300"), VENCIMENTO);

		assertThat(conta.getFornecedor()).isEqualTo("Imobiliária");
		assertThat(conta.getStatus()).isEqualTo(StatusConta.ABERTA);
	}

	@Test
	void recusaDadosInvalidos() {
		Dinheiro valor = Dinheiro.de("100");
		assertThatThrownBy(() -> new ContaReceber(null, null, "D", valor, VENCIMENTO))
				.isInstanceOf(ValidacaoException.class).hasMessage("O cliente da conta a receber é obrigatório.");
		assertThatThrownBy(() -> new ContaReceber(CLIENTE, null, " ", valor, VENCIMENTO))
				.isInstanceOf(ValidacaoException.class).hasMessage("A descrição da conta é obrigatória.");
		assertThatThrownBy(() -> new ContaReceber(CLIENTE, null, "x".repeat(501), valor, VENCIMENTO))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new ContaReceber(CLIENTE, null, "D", Dinheiro.ZERO, VENCIMENTO))
				.isInstanceOf(ValidacaoException.class).hasMessage("O valor da conta deve ser maior que zero.");
		assertThatThrownBy(() -> new ContaReceber(CLIENTE, null, "D", valor, null))
				.isInstanceOf(ValidacaoException.class).hasMessage("O vencimento da conta é obrigatório.");
		assertThatThrownBy(() -> new ContaPagar(" ", "D", valor, VENCIMENTO))
				.isInstanceOf(ValidacaoException.class).hasMessage("O fornecedor da conta a pagar é obrigatório.");
		assertThatThrownBy(() -> new ContaPagar("x".repeat(201), "D", valor, VENCIMENTO))
				.isInstanceOf(ValidacaoException.class);
	}

	@Test
	void abertaComVencimentoPassadoEstaAtrasada() {
		ContaReceber conta = new ContaReceber(CLIENTE, null, "D", Dinheiro.de("1"), VENCIMENTO);

		assertThat(conta.situacao(VENCIMENTO.minusDays(1))).isEqualTo(StatusConta.ABERTA);
		assertThat(conta.situacao(VENCIMENTO)).isEqualTo(StatusConta.ABERTA);
		assertThat(conta.situacao(VENCIMENTO.plusDays(1))).isEqualTo(StatusConta.ATRASADA);
		conta.cancelar();
		assertThat(conta.situacao(VENCIMENTO.plusDays(1))).isEqualTo(StatusConta.CANCELADA);
	}

	@Test
	void alterarDizSeMudou() {
		UUID honorario = UUID.randomUUID();
		ContaReceber conta = new ContaReceber(CLIENTE, honorario, "Parcela", Dinheiro.de("100"), VENCIMENTO);

		assertThat(conta.alterar(CLIENTE, honorario, " Parcela ", Dinheiro.de("100.0"), VENCIMENTO)).isFalse();
		assertThat(conta.alterar(CLIENTE, null, "Parcela", Dinheiro.de("100"), VENCIMENTO.plusDays(5))).isTrue();
		assertThat(conta.getHonorarioId()).isNull();
		assertThat(conta.getVencimento()).isEqualTo(VENCIMENTO.plusDays(5));

		ContaPagar aPagar = new ContaPagar("Fornecedor", "Aluguel", Dinheiro.de("100"), VENCIMENTO);
		assertThat(aPagar.alterar("Fornecedor", "Aluguel", Dinheiro.de("100"), VENCIMENTO)).isFalse();
		assertThat(aPagar.alterar("Outro", "Aluguel", Dinheiro.de("100"), VENCIMENTO)).isTrue();
	}

	@Test
	void alteracaoInvalidaNaoMudaNada() {
		ContaPagar conta = new ContaPagar("Fornecedor", "Aluguel", Dinheiro.de("100"), VENCIMENTO);

		assertThatThrownBy(() -> conta.alterar("Outro", "Novo", Dinheiro.ZERO, VENCIMENTO))
				.isInstanceOf(ValidacaoException.class);
		assertThat(conta.getFornecedor()).isEqualTo("Fornecedor");
		assertThat(conta.getDescricao()).isEqualTo("Aluguel");
	}

	@Test
	void canceladaNaoEEditadaECancelarDeNovoNaoMuda() {
		ContaReceber conta = new ContaReceber(CLIENTE, null, "D", Dinheiro.de("1"), VENCIMENTO);

		assertThat(conta.cancelar()).isTrue();
		assertThat(conta.cancelar()).isFalse();
		assertThat(conta.getStatus()).isEqualTo(StatusConta.CANCELADA);
		assertThatThrownBy(() -> conta.alterar(CLIENTE, null, "Nova", Dinheiro.de("1"), VENCIMENTO))
				.isInstanceOf(ContaNaoEditavelException.class).hasMessageContaining("CANCELADA");
		assertThat(conta.getDescricao()).isEqualTo("D");
	}

	@Test
	void hojeEhNoFusoDoEscritorio() {
		// 01:30 UTC do dia 11 ainda é dia 10 em São Paulo (UTC-3).
		Clock relogio = Clock.fixed(Instant.parse("2026-12-11T01:30:00Z"), ZoneOffset.UTC);

		assertThat(Conta.hoje(relogio)).isEqualTo(LocalDate.of(2026, 12, 10));
	}

}
