package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Honorário inexistente ou de outro escritório (HU22, RN02). */
public class HonorarioNaoEncontradoException extends RecursoNaoEncontradoException {

	public HonorarioNaoEncontradoException() {
		super("honorario-nao-encontrado", "Honorário não encontrado.");
	}

}
