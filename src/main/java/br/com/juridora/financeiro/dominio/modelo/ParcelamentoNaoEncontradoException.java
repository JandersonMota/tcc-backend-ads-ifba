package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Parcelamento inexistente, de outro escritório ou do outro tipo de conta (HU31, RN02). */
public class ParcelamentoNaoEncontradoException extends RecursoNaoEncontradoException {

	public ParcelamentoNaoEncontradoException() {
		super("parcelamento-nao-encontrado", "Parcelamento não encontrado.");
	}

}
