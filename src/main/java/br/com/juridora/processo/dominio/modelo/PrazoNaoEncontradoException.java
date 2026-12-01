package br.com.juridora.processo.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Prazo inexistente ou de outro processo (HU27). */
public class PrazoNaoEncontradoException extends RecursoNaoEncontradoException {

	public PrazoNaoEncontradoException() {
		super("prazo-nao-encontrado", "Prazo não encontrado no processo.");
	}

}
