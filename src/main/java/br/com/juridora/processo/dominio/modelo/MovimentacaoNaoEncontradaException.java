package br.com.juridora.processo.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Movimentação inexistente ou de outro processo (HU16). */
public class MovimentacaoNaoEncontradaException extends RecursoNaoEncontradoException {

	public MovimentacaoNaoEncontradaException() {
		super("movimentacao-nao-encontrada", "Movimentação não encontrada no processo.");
	}

}
