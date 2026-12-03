package br.com.juridora.financeiro.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** HU31 (parcelas): o parcelamento divide o valor total e a parcela mantém os vínculos. */
class ParcelamentoTest {

	private static final LocalDate JANEIRO = LocalDate.of(2027, 1, 31);

	@Test
	void divideOValorComADiferencaDeCentavosNaPrimeiraParcela() {
		Parcelamento parcelamento = new Parcelamento(TipoParcelamento.RECEBER, "  Honorários ", Dinheiro.de("100.00"),
				3, JANEIRO);

		List<Parcela> parcelas = parcelamento.parcelas();

		assertThat(parcelas).extracting(Parcela::numero).containsExactly(1, 2, 3);
		assertThat(parcelas).extracting(parcela -> parcela.valor().toString())
				.containsExactly("33.34", "33.33", "33.33");
		assertThat(parcelas).extracting(Parcela::descricao)
				.containsExactly("Honorários (1/3)", "Honorários (2/3)", "Honorários (3/3)");
		assertThat(parcelas.stream().map(Parcela::valor).reduce(Dinheiro.ZERO, Dinheiro::somar))
				.isEqualTo(Dinheiro.de("100.00"));
		assertThat(parcelamento.getDescricao()).isEqualTo("Honorários");
	}

	@Test
	void valorQueDivideExatoDaParcelasIguais() {
		List<Parcela> parcelas = new Parcelamento(TipoParcelamento.PAGAR, "Computadores", Dinheiro.de("8000"), 10,
				JANEIRO).parcelas();

		assertThat(parcelas).hasSize(10).allSatisfy(parcela -> assertThat(parcela.valor()).isEqualTo(Dinheiro.de("800")));
	}

	@Test
	void venceUmaVezPorMesNoUltimoDiaDoMesMaisCurto() {
		List<Parcela> parcelas = new Parcelamento(TipoParcelamento.RECEBER, "Honorários", Dinheiro.de("400"), 4,
				JANEIRO).parcelas();

		assertThat(parcelas).extracting(Parcela::vencimento).containsExactly(LocalDate.of(2027, 1, 31),
				LocalDate.of(2027, 2, 28), LocalDate.of(2027, 3, 31), LocalDate.of(2027, 4, 30));
	}

	@Test
	void recusaDadosInvalidos() {
		Dinheiro cem = Dinheiro.de("100");
		assertThatThrownBy(() -> new Parcelamento(TipoParcelamento.RECEBER, "Honorários", cem, 1, JANEIRO))
				.isInstanceOf(ValidacaoException.class).hasMessage("O parcelamento deve ter de 2 a 120 parcelas.");
		assertThatThrownBy(() -> new Parcelamento(TipoParcelamento.RECEBER, "Honorários", cem, 121, JANEIRO))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Parcelamento(TipoParcelamento.RECEBER, "Honorários", Dinheiro.de("0.02"), 3,
				JANEIRO)).isInstanceOf(ValidacaoException.class)
				.hasMessage("O valor total não dá ao menos R$ 0.01 por parcela.");
		assertThatThrownBy(() -> new Parcelamento(TipoParcelamento.RECEBER, "Honorários", Dinheiro.ZERO, 2, JANEIRO))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Parcelamento(TipoParcelamento.RECEBER, " ", cem, 2, JANEIRO))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Parcelamento(TipoParcelamento.RECEBER, "x".repeat(491), cem, 2, JANEIRO))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Parcelamento(TipoParcelamento.RECEBER, "Honorários", cem, 2, null))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Parcelamento(null, "Honorários", cem, 2, JANEIRO))
				.isInstanceOf(ValidacaoException.class);

		// O maior parcelamento cabe na descrição da conta.
		Parcelamento maior = new Parcelamento(TipoParcelamento.PAGAR, "x".repeat(490), Dinheiro.de("120"), 120, JANEIRO);
		assertThat(maior.parcelas().getLast().descricao()).hasSize(Conta.TAMANHO_DESCRICAO);
	}

	@Test
	void parcelaMantemClienteEHonorarioENaoSaiSozinha() {
		UUID cliente = UUID.randomUUID();
		UUID honorario = UUID.randomUUID();
		ContaReceber parcela = new ContaReceber(cliente, honorario, "Honorários (1/2)", Dinheiro.de("50"), JANEIRO);
		parcela.tornarParcela(UUID.randomUUID(), 1);

		assertThat(parcela.ehParcela()).isTrue();
		assertThat(parcela.getParcela()).isEqualTo(1);
		assertThat(parcela.alterar(cliente, honorario, "Honorários (1/2)", Dinheiro.de("60"), JANEIRO.plusDays(1)))
				.as("valor e vencimento mudam").isTrue();
		assertThatThrownBy(() -> parcela.alterar(UUID.randomUUID(), honorario, "Outra", Dinheiro.de("60"), JANEIRO))
				.isInstanceOf(ParcelaDeParcelamentoException.class);
		assertThatThrownBy(() -> parcela.alterar(cliente, null, "Outra", Dinheiro.de("60"), JANEIRO))
				.isInstanceOf(ParcelaDeParcelamentoException.class);
		assertThatThrownBy(parcela::exigirForaDeParcelamento).isInstanceOf(ParcelaDeParcelamentoException.class);
		assertThat(parcela.cancelar()).as("cancela sozinha").isTrue();
	}

	@Test
	void contaAvulsaMudaVinculosESaiSozinha() {
		ContaReceber avulsa = new ContaReceber(UUID.randomUUID(), null, "Consulta", Dinheiro.de("50"), JANEIRO);

		assertThat(avulsa.ehParcela()).isFalse();
		assertThat(avulsa.getParcela()).isNull();
		assertThat(avulsa.alterar(UUID.randomUUID(), null, "Consulta", Dinheiro.de("50"), JANEIRO)).isTrue();
		avulsa.exigirForaDeParcelamento();
	}

	@Test
	void soAContaNovaViraParcela() {
		ContaPagar conta = new ContaPagar("Papelaria", "Papel (1/2)", Dinheiro.de("10"), JANEIRO);
		conta.tornarParcela(UUID.randomUUID(), 1);
		assertThatThrownBy(() -> conta.tornarParcela(UUID.randomUUID(), 2)).isInstanceOf(IllegalStateException.class);

		ContaPagar gravada = new ContaPagar("Papelaria", "Papel", Dinheiro.de("10"), JANEIRO);
		ReflectionTestUtils.setField(gravada, "id", UUID.randomUUID());
		assertThatThrownBy(() -> gravada.tornarParcela(UUID.randomUUID(), 1)).isInstanceOf(IllegalStateException.class);
	}

}
