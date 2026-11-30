package br.com.juridora.atividade.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Atividade inexistente ou de outro escritório (HU18, RN02). */
public class AtividadeNaoEncontradaException extends RecursoNaoEncontradoException {

	public AtividadeNaoEncontradaException() {
		super("atividade-nao-encontrada", "Atividade não encontrada.");
	}

}
