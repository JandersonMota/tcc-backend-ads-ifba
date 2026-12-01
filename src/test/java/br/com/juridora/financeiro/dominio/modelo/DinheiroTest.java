package br.com.juridora.financeiro.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.Test;

/** RN22: valores em reais com duas casas, sem ponto flutuante. */
class DinheiroTest {

	@Test
	void guardaSempreDuasCasas() {
		assertThat(Dinheiro.de("1500").toString()).isEqualTo("1500.00");
		assertThat(Dinheiro.de("1500.5").valor()).isEqualByComparingTo("1500.50").hasScaleOf(2);
		assertThat(Dinheiro.de("1500.500")).isEqualTo(Dinheiro.de("1500.50"));
		assertThat(new Dinheiro(new BigDecimal("1E+3")).toString()).isEqualTo("1000.00");
	}

	@Test
	void somaCentavosSemErroDeArredondamento() {
		// CT43: 0,10 + 0,20 = 0,30 exatos.
		assertThat(Dinheiro.de("0.10").somar(Dinheiro.de("0.20"))).isEqualTo(Dinheiro.de("0.30"));
	}

	@Test
	void recusaMaisDeDuasCasasEValoresGrandesDemais() {
		assertThatThrownBy(() -> Dinheiro.de("0.001")).isInstanceOf(ValidacaoException.class)
				.hasMessage("O valor deve ter no máximo 2 casas decimais.");
		assertThatThrownBy(() -> Dinheiro.de("10000000000000")).isInstanceOf(ValidacaoException.class)
				.hasMessage("O valor deve ter no máximo 13 dígitos inteiros.");
		assertThat(Dinheiro.de("9999999999999.99").toString()).isEqualTo("9999999999999.99");
		assertThatThrownBy(() -> new Dinheiro(null)).isInstanceOf(ValidacaoException.class);
	}

	@Test
	void positivoSoAcimaDeZero() {
		assertThat(Dinheiro.de("0.01").positivo()).isTrue();
		assertThat(Dinheiro.ZERO.positivo()).isFalse();
		assertThat(Dinheiro.de("-1").positivo()).isFalse();
	}

}
