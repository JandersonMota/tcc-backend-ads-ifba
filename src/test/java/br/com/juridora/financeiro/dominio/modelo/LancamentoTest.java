package br.com.juridora.financeiro.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** HU25: receitas e despesas avulsas e as geradas por pagamento. */
class LancamentoTest {

	private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);

	@Test
	void avulsaNasceComDadosLimpos() {
		Receita receita = Receita.avulsa("  Venda de móveis ", Dinheiro.de("350"), HOJE, HOJE);

		assertThat(receita.getDescricao()).isEqualTo("Venda de móveis");
		assertThat(receita.getValor()).isEqualTo(Dinheiro.de("350.00"));
		assertThat(receita.getData()).isEqualTo(HOJE);
		assertThat(receita.avulso()).isTrue();
		assertThat(OrigemLancamento.de(receita)).isEqualTo(OrigemLancamento.AVULSA);
	}

	@Test
	void recusaDadosInvalidosEDataFutura() {
		Dinheiro valor = Dinheiro.de("10");
		assertThatThrownBy(() -> Despesa.avulsa(" ", valor, HOJE, HOJE)).isInstanceOf(ValidacaoException.class)
				.hasMessage("A descrição do lançamento é obrigatória.");
		assertThatThrownBy(() -> Despesa.avulsa("x".repeat(501), valor, HOJE, HOJE))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> Despesa.avulsa("D", Dinheiro.ZERO, HOJE, HOJE)).isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> Despesa.avulsa("D", valor, null, HOJE)).isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> Despesa.avulsa("D", valor, HOJE.plusDays(1), HOJE))
				.isInstanceOf(ValidacaoException.class).hasMessage("A data do lançamento não pode ser futura.");
	}

	@Test
	void alterarDizSeMudouEInvalidoNaoMudaNada() {
		Despesa despesa = Despesa.avulsa("Papelaria", Dinheiro.de("80"), HOJE, HOJE);

		assertThat(despesa.alterar(" Papelaria ", Dinheiro.de("80.0"), HOJE, HOJE)).isFalse();
		assertThat(despesa.alterar("Papelaria", Dinheiro.de("85"), HOJE.minusDays(1), HOJE)).isTrue();
		assertThat(despesa.getData()).isEqualTo(HOJE.minusDays(1));
		assertThatThrownBy(() -> despesa.alterar("Outra", Dinheiro.de("1"), HOJE.plusDays(1), HOJE))
				.isInstanceOf(ValidacaoException.class);
		assertThat(despesa.getDescricao()).isEqualTo("Papelaria");
	}

	@Test
	void geradaPorPagamentoNaoEAlteradaNemExcluidaAqui() {
		ContaReceber conta = new ContaReceber(UUID.randomUUID(), null, "Parcela", Dinheiro.de("100"), HOJE);
		Pagamento pagamento = conta.registrarPagamento(HOJE, Dinheiro.de("100"), FormaPagamento.PIX, HOJE);
		ReflectionTestUtils.setField(pagamento, "id", UUID.randomUUID());
		Receita receita = Receita.doRecebimento(conta, pagamento);

		assertThat(OrigemLancamento.de(receita)).isEqualTo(OrigemLancamento.PAGAMENTO);
		assertThatThrownBy(receita::exigirAvulso).isInstanceOf(LancamentoDePagamentoException.class)
				.hasMessageContaining("Estorne");
		assertThatThrownBy(() -> receita.alterar("Outra", Dinheiro.de("1"), HOJE, HOJE))
				.isInstanceOf(LancamentoDePagamentoException.class);
		assertThat(receita.getDescricao()).isEqualTo("Parcela");
	}

}
