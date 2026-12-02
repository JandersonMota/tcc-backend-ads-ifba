package br.com.juridora.atividade.dominio.modelo;

import br.com.juridora.compartilhado.excecao.ConflitoException;

/** Já existe equipe com esse nome no escritório, sem diferenciar maiúsculas (HU28, 409). */
public class NomeDeEquipeJaUsadoException extends ConflitoException {

	public NomeDeEquipeJaUsadoException() {
		super("equipe-ja-existe", "Já existe uma equipe com este nome.");
	}

}
