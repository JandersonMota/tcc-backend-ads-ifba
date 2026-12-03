package br.com.juridora.financeiro.aplicacao.casodeuso;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * HU31: o honorário do contrato é do mesmo cliente e, se o contrato tiver processo, do mesmo
 * processo (decisão do autor em 03/12/2026).
 */
public class HonorarioForaDoContratoException extends RegraNegocioException {

	HonorarioForaDoContratoException() {
		super("honorario-fora-do-contrato", "O honorário precisa ser do mesmo cliente do contrato e, se o"
				+ " contrato tiver processo, do mesmo processo.");
	}

}
