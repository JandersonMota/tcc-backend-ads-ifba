package br.com.juridora.atividade.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * A equipe informada não pode receber a atividade (HU28): não existe no escritório (também se for
 * de outro, RN02) ou não tem membro ativo para assumi-la.
 */
public class EquipeNaoDelegavelException extends RegraNegocioException {

	private EquipeNaoDelegavelException(String mensagem) {
		super("equipe-nao-delegavel", mensagem);
	}

	static EquipeNaoDelegavelException inexistente(UUID equipeId) {
		return new EquipeNaoDelegavelException("Equipe " + equipeId + " não encontrada no escritório.");
	}

	static EquipeNaoDelegavelException semMembrosAtivos(UUID equipeId) {
		return new EquipeNaoDelegavelException("A equipe " + equipeId
				+ " não tem membro ativo para assumir a atividade.");
	}

}
