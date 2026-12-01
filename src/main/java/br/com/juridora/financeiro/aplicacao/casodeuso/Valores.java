package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.math.BigDecimal;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;

/** Apoio dos casos de uso: o valor do comando como {@link Dinheiro}. */
final class Valores {

	private Valores() {
	}

	/** @throws ValidacaoException se o valor faltar ou não for um valor em reais válido (RN22) */
	static Dinheiro dinheiro(BigDecimal valor) {
		if (valor == null) {
			throw new ValidacaoException("O valor do honorário é obrigatório.");
		}
		return new Dinheiro(valor);
	}

}
