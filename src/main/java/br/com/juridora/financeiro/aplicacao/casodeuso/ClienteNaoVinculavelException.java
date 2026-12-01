package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * O cliente informado não pode receber o honorário (HU22): não existe no escritório (também se for
 * de outro, RN02) ou está desativado. Mesmo tipo de problema dos envolvidos do processo (HU15).
 */
public class ClienteNaoVinculavelException extends RegraNegocioException {

	private ClienteNaoVinculavelException(String mensagem) {
		super("cliente-nao-vinculavel", mensagem);
	}

	static ClienteNaoVinculavelException inexistente(UUID clienteId) {
		return new ClienteNaoVinculavelException("Cliente " + clienteId + " não encontrado no escritório.");
	}

	static ClienteNaoVinculavelException desativado(UUID clienteId) {
		return new ClienteNaoVinculavelException("O cliente " + clienteId
				+ " está desativado. Reative-o para registrar o honorário.");
	}

}
