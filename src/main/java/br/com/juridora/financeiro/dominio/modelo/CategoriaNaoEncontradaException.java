package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Categoria inexistente ou de outro escritório (HU31, RN02). */
public class CategoriaNaoEncontradaException extends RecursoNaoEncontradoException {

	public CategoriaNaoEncontradaException() {
		super("categoria-nao-encontrada", "Categoria não encontrada.");
	}

}
