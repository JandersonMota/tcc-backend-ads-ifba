package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** O honorário informado na conta a receber não existe no escritório (HU23; também se for de outro, RN02). */
public class HonorarioNaoVinculavelException extends RegraNegocioException {

	HonorarioNaoVinculavelException(UUID honorarioId) {
		super("honorario-nao-vinculavel", "Honorário " + honorarioId + " não encontrado no escritório.");
	}

}
