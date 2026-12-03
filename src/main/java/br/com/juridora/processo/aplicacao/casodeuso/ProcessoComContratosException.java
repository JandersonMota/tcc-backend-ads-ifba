package br.com.juridora.processo.aplicacao.casodeuso;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** HU31: processo com contrato não sai; pode ser desativado, ou os contratos excluídos antes. */
public class ProcessoComContratosException extends RegraNegocioException {

	public ProcessoComContratosException() {
		super("processo-com-contratos", "O processo tem contratos registrados e não pode ser excluído."
				+ " Exclua os contratos ou desative o processo.");
	}

}
