package br.com.juridora.cliente.aplicacao;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** HU23: cliente com conta a receber não sai; pode ser desativado, ou as contas excluídas antes. */
public class ClienteComContasException extends RegraNegocioException {

	public ClienteComContasException() {
		super("cliente-com-contas", "O cliente tem contas a receber e não pode ser excluído."
				+ " Exclua as contas ou desative o cliente.");
	}

}
