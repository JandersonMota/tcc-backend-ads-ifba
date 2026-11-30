package br.com.juridora.atividade.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * O usuário informado não pode receber a atividade (HU19, RN16): não existe no escritório (também
 * se for de outro, RN02) ou está desativado.
 */
public class ResponsavelNaoDelegavelException extends RegraNegocioException {

	private ResponsavelNaoDelegavelException(String mensagem) {
		super("responsavel-nao-delegavel", mensagem);
	}

	static ResponsavelNaoDelegavelException inexistente(UUID usuarioId) {
		return new ResponsavelNaoDelegavelException("Usuário " + usuarioId + " não encontrado no escritório.");
	}

	static ResponsavelNaoDelegavelException desativado(UUID usuarioId) {
		return new ResponsavelNaoDelegavelException("O usuário " + usuarioId
				+ " está desativado e não pode receber atividades.");
	}

}
