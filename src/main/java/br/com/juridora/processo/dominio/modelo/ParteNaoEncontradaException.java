package br.com.juridora.processo.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Parte inexistente ou de outro processo (HU15). */
public class ParteNaoEncontradaException extends RecursoNaoEncontradoException {

	public ParteNaoEncontradaException() {
		super("parte-nao-encontrada", "Parte não encontrada no processo.");
	}

}
