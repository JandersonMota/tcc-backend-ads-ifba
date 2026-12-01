package br.com.juridora.financeiro.aplicacao.casodeuso;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;

/**
 * HU23: a soma das contas não canceladas de um honorário não passa do valor total dele (decisão do
 * autor em 01/12/2026).
 */
public class ContasExcedemHonorarioException extends RegraNegocioException {

	ContasExcedemHonorarioException(Dinheiro total, Dinheiro disponivel) {
		super("contas-excedem-honorario", "As contas do honorário passariam do valor total (R$ " + total
				+ "). Disponível para esta conta: R$ " + disponivel + ".");
	}

}
