package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** HU23: a conta a receber de um honorário é do mesmo cliente do honorário. */
public class HonorarioDeOutroClienteException extends RegraNegocioException {

	HonorarioDeOutroClienteException(UUID honorarioId, UUID clienteId) {
		super("honorario-de-outro-cliente", "O honorário " + honorarioId + " não é do cliente " + clienteId + ".");
	}

}
