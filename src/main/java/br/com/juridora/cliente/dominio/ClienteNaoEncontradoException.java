package br.com.juridora.cliente.dominio;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Cliente inexistente ou de outro escritório (RN02: as duas situações respondem 404). */
public class ClienteNaoEncontradoException extends RecursoNaoEncontradoException {

	public ClienteNaoEncontradoException() {
		super("cliente-nao-encontrado", "Cliente não encontrado.");
	}

}
