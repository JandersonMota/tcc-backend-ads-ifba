package br.com.juridora.processo.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * O usuário informado não pode ser responsável pelo prazo ou pela audiência (HU27): não existe no
 * escritório (também se for de outro, RN02) ou está desativado. Quem já era responsável continua,
 * mesmo desativado.
 */
public class ResponsavelNaoVinculavelException extends RegraNegocioException {

	private ResponsavelNaoVinculavelException(String mensagem) {
		super("responsavel-nao-vinculavel", mensagem);
	}

	static ResponsavelNaoVinculavelException inexistente(UUID usuarioId) {
		return new ResponsavelNaoVinculavelException("Usuário " + usuarioId + " não encontrado no escritório.");
	}

	static ResponsavelNaoVinculavelException desativado(UUID usuarioId) {
		return new ResponsavelNaoVinculavelException("O usuário " + usuarioId
				+ " está desativado e não pode ser responsável.");
	}

}
