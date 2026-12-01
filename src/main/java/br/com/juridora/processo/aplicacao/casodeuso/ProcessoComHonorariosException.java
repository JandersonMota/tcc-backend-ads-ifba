package br.com.juridora.processo.aplicacao.casodeuso;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** HU22: processo com honorário não sai; pode ser desativado, ou os honorários excluídos antes. */
public class ProcessoComHonorariosException extends RegraNegocioException {

	public ProcessoComHonorariosException() {
		super("processo-com-honorarios", "O processo tem honorários registrados e não pode ser excluído."
				+ " Exclua os honorários ou desative o processo.");
	}

}
