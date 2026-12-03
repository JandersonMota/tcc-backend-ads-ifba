package br.com.juridora.cliente.aplicacao;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** HU31: cliente com contrato não sai; pode ser desativado, ou os contratos excluídos antes. */
public class ClienteComContratosException extends RegraNegocioException {

	public ClienteComContratosException() {
		super("cliente-com-contratos", "O cliente tem contratos registrados e não pode ser excluído."
				+ " Exclua os contratos ou desative o cliente.");
	}

}
