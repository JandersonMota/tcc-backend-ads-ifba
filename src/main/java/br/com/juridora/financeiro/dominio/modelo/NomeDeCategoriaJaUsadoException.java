package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.ConflitoException;

/** Já existe categoria do mesmo tipo com esse nome no escritório, sem diferenciar maiúsculas (HU31, 409). */
public class NomeDeCategoriaJaUsadoException extends ConflitoException {

	public NomeDeCategoriaJaUsadoException() {
		super("categoria-ja-existe", "Já existe uma categoria deste tipo com este nome.");
	}

}
