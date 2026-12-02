package br.com.juridora.atividade.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Comentário inexistente, de outra atividade ou de outro escritório (HU29, RN02). */
public class ComentarioNaoEncontradoException extends RecursoNaoEncontradoException {

	public ComentarioNaoEncontradoException() {
		super("comentario-nao-encontrado", "Comentário não encontrado.");
	}

}
