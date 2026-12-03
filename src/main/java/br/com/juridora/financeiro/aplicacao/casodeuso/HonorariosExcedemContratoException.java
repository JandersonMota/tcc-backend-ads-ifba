package br.com.juridora.financeiro.aplicacao.casodeuso;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;

/** HU31: os honorários de um contrato somam até o valor dele (decisão do autor em 03/12/2026). */
public class HonorariosExcedemContratoException extends RegraNegocioException {

	HonorariosExcedemContratoException(Dinheiro disponivel) {
		super("honorarios-excedem-contrato", "Os honorários do contrato passariam do valor dele. Disponível no"
				+ " contrato: R$ " + disponivel + ".");
	}

}
