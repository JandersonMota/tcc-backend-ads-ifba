package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Centro de custo inexistente ou de outro escritório (HU31, RN02). */
public class CentroCustoNaoEncontradoException extends RecursoNaoEncontradoException {

	public CentroCustoNaoEncontradoException() {
		super("centro-custo-nao-encontrado", "Centro de custo não encontrado.");
	}

}
