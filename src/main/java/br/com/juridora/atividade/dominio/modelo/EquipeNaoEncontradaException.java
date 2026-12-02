package br.com.juridora.atividade.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Equipe inexistente ou de outro escritório (HU28, RN02). */
public class EquipeNaoEncontradaException extends RecursoNaoEncontradoException {

	public EquipeNaoEncontradaException() {
		super("equipe-nao-encontrada", "Equipe não encontrada.");
	}

}
