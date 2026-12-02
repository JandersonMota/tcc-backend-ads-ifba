package br.com.juridora.atividade.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * O usuário informado não pode entrar na equipe (HU28): não existe no escritório (também se for de
 * outro, RN02) ou está desativado. Quem já era membro continua, mesmo desativado.
 */
public class MembroNaoVinculavelException extends RegraNegocioException {

	private MembroNaoVinculavelException(String mensagem) {
		super("membro-nao-vinculavel", mensagem);
	}

	static MembroNaoVinculavelException inexistente(UUID usuarioId) {
		return new MembroNaoVinculavelException("Usuário " + usuarioId + " não encontrado no escritório.");
	}

	static MembroNaoVinculavelException desativado(UUID usuarioId) {
		return new MembroNaoVinculavelException("O usuário " + usuarioId
				+ " está desativado e não pode entrar na equipe.");
	}

}
