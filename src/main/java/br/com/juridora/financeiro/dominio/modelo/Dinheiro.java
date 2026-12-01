package br.com.juridora.financeiro.dominio.modelo;

import java.math.BigDecimal;
import java.util.Objects;

import br.com.juridora.compartilhado.excecao.ValidacaoException;

/**
 * Valor em reais com duas casas decimais, nunca em ponto flutuante (RN22). Value object do módulo
 * financeiro: {@code 1500}, {@code 1500.5} e {@code 1500.50} são o mesmo valor; mais de duas casas
 * decimais (ex.: {@code 0.001}) é recusado em vez de arredondado, para não mudar o que foi informado.
 *
 * @param valor sempre com escala 2
 */
public record Dinheiro(BigDecimal valor) {

	public static final int CASAS_DECIMAIS = 2;

	/** Dígitos antes da vírgula; as colunas de valor são {@code NUMERIC(15, 2)}. */
	public static final int DIGITOS_INTEIROS = 13;

	public static final Dinheiro ZERO = new Dinheiro(BigDecimal.ZERO);

	/** @throws ValidacaoException se o valor for nulo, tiver mais de duas casas ou não couber na coluna */
	public Dinheiro {
		if (valor == null) {
			throw new ValidacaoException("O valor é obrigatório.");
		}
		if (valor.stripTrailingZeros().scale() > CASAS_DECIMAIS) {
			throw new ValidacaoException("O valor deve ter no máximo " + CASAS_DECIMAIS + " casas decimais.");
		}
		valor = valor.setScale(CASAS_DECIMAIS);
		if (valor.precision() - valor.scale() > DIGITOS_INTEIROS) {
			throw new ValidacaoException("O valor deve ter no máximo " + DIGITOS_INTEIROS + " dígitos inteiros.");
		}
	}

	/** {@code "1500.50"} → R$ 1.500,50. */
	public static Dinheiro de(String valor) {
		Objects.requireNonNull(valor, "valor é obrigatório");
		return new Dinheiro(new BigDecimal(valor));
	}

	public boolean positivo() {
		return valor.signum() > 0;
	}

	public Dinheiro somar(Dinheiro outro) {
		return new Dinheiro(valor.add(outro.valor));
	}

	/** Pode dar negativo. */
	public Dinheiro subtrair(Dinheiro outro) {
		return new Dinheiro(valor.subtract(outro.valor));
	}

	public boolean maiorQue(Dinheiro outro) {
		return valor.compareTo(outro.valor) > 0;
	}

	/** O valor sem notação científica e com as duas casas (ex.: {@code 1500.00}). */
	@Override
	public String toString() {
		return valor.toPlainString();
	}

}
