package br.com.juridora.processo.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * O usuário informado não pode ser advogado responsável (HU15): não existe no escritório (também
 * se for de outro, RN02) ou está desativado. Quem já era responsável continua, mesmo desativado.
 */
public class AdvogadoNaoVinculavelException extends RegraNegocioException {

	private AdvogadoNaoVinculavelException(String mensagem) {
		super("advogado-nao-vinculavel", mensagem);
	}

	static AdvogadoNaoVinculavelException inexistente(UUID usuarioId) {
		return new AdvogadoNaoVinculavelException("Usuário " + usuarioId + " não encontrado no escritório.");
	}

	static AdvogadoNaoVinculavelException desativado(UUID usuarioId) {
		return new AdvogadoNaoVinculavelException("O usuário " + usuarioId
				+ " está desativado e não pode ser responsável pelo processo.");
	}

}
