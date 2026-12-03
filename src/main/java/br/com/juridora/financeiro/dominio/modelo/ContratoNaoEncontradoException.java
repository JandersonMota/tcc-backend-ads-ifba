package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Contrato inexistente ou de outro escritório (HU31, RN02). */
public class ContratoNaoEncontradoException extends RecursoNaoEncontradoException {

	public ContratoNaoEncontradoException() {
		super("contrato-nao-encontrado", "Contrato não encontrado.");
	}

}
