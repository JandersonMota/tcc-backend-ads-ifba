package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Receita ou despesa inexistente ou de outro escritório (HU25, RN02). */
public class LancamentoNaoEncontradoException extends RecursoNaoEncontradoException {

	private LancamentoNaoEncontradoException(String codigo, String mensagem) {
		super(codigo, mensagem);
	}

	public static LancamentoNaoEncontradoException receita() {
		return new LancamentoNaoEncontradoException("receita-nao-encontrada", "Receita não encontrada.");
	}

	public static LancamentoNaoEncontradoException despesa() {
		return new LancamentoNaoEncontradoException("despesa-nao-encontrada", "Despesa não encontrada.");
	}

}
