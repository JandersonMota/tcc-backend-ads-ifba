package br.com.juridora.atividade.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * O processo informado não pode entrar na atividade (HU18): não existe no escritório (também se
 * for de outro, RN02) ou está desativado. Processo suspenso entra.
 */
public class ProcessoNaoVinculavelException extends RegraNegocioException {

	private ProcessoNaoVinculavelException(String mensagem) {
		super("processo-nao-vinculavel", mensagem);
	}

	static ProcessoNaoVinculavelException inexistente(UUID processoId) {
		return new ProcessoNaoVinculavelException("Processo " + processoId + " não encontrado no escritório.");
	}

	static ProcessoNaoVinculavelException desativado(UUID processoId) {
		return new ProcessoNaoVinculavelException("O processo " + processoId
				+ " está desativado. Reative-o para vinculá-lo à atividade.");
	}

}
