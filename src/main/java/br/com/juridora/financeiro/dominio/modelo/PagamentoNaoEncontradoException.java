package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Pagamento inexistente, de outra conta ou de outro escritório (HU24, RN02). */
public class PagamentoNaoEncontradoException extends RecursoNaoEncontradoException {

	public PagamentoNaoEncontradoException() {
		super("pagamento-nao-encontrado", "Pagamento não encontrado.");
	}

}
