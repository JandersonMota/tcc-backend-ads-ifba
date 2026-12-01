package br.com.juridora.cliente.aplicacao;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** HU22: cliente com honorário não sai; pode ser desativado, ou os honorários excluídos antes. */
public class ClienteComHonorariosException extends RegraNegocioException {

	public ClienteComHonorariosException() {
		super("cliente-com-honorarios", "O cliente tem honorários registrados e não pode ser excluído."
				+ " Exclua os honorários ou desative o cliente.");
	}

}
