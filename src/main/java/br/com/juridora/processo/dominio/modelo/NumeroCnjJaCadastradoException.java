package br.com.juridora.processo.dominio.modelo;

import br.com.juridora.compartilhado.excecao.ConflitoException;

/**
 * O número CNJ já pertence a outro processo do escritório (RN11), qualquer que seja o status.
 * Em outro escritório o mesmo número é permitido.
 */
public class NumeroCnjJaCadastradoException extends ConflitoException {

	public NumeroCnjJaCadastradoException() {
		super("numero-cnj-ja-cadastrado", "Já existe um processo com este número CNJ no escritório.");
	}

}
