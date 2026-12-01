package br.com.juridora.processo.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Audiência inexistente ou de outro processo (HU27). */
public class AudienciaNaoEncontradaException extends RecursoNaoEncontradoException {

	public AudienciaNaoEncontradaException() {
		super("audiencia-nao-encontrada", "Audiência não encontrada no processo.");
	}

}
