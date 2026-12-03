package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** O centro de custo informado não existe no escritório (HU31; também se for de outro, RN02). */
public class CentroCustoNaoVinculavelException extends RegraNegocioException {

	CentroCustoNaoVinculavelException(UUID centroCustoId) {
		super("centro-custo-nao-vinculavel", "Centro de custo " + centroCustoId + " não encontrado no escritório.");
	}

}
