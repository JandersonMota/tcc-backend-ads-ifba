package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Conta a receber ou a pagar inexistente ou de outro escritório (HU23, RN02). */
public class ContaNaoEncontradaException extends RecursoNaoEncontradoException {

	public ContaNaoEncontradaException() {
		super("conta-nao-encontrada", "Conta não encontrada.");
	}

}
