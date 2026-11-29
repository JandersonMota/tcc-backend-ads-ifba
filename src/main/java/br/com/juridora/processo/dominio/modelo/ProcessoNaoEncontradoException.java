package br.com.juridora.processo.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Processo inexistente ou de outro escritório (RN02: as duas situações respondem 404). */
public class ProcessoNaoEncontradoException extends RecursoNaoEncontradoException {

	public ProcessoNaoEncontradoException() {
		super("processo-nao-encontrado", "Processo não encontrado.");
	}

}
