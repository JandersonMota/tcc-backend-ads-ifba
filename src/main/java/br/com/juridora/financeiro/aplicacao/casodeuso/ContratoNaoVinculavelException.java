package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * HU31: o contrato informado no honorário não existe no escritório (também se for de outro, RN02)
 * ou não está vigente. O honorário que já estava no contrato continua nele, mesmo encerrado ou
 * cancelado depois (decisão do autor em 03/12/2026).
 */
public class ContratoNaoVinculavelException extends RegraNegocioException {

	private ContratoNaoVinculavelException(String mensagem) {
		super("contrato-nao-vinculavel", mensagem);
	}

	static ContratoNaoVinculavelException inexistente(UUID contratoId) {
		return new ContratoNaoVinculavelException("Contrato " + contratoId + " não encontrado no escritório.");
	}

	static ContratoNaoVinculavelException naoVigente(UUID contratoId) {
		return new ContratoNaoVinculavelException("O contrato " + contratoId
				+ " não está vigente e não recebe honorários novos. Reabra-o antes.");
	}

}
