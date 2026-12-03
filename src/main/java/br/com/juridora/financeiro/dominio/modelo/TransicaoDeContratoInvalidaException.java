package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * HU31: encerrar ou cancelar só o contrato vigente (o encerrado não é cancelado, nem o contrário);
 * reabra-o antes.
 */
public class TransicaoDeContratoInvalidaException extends RegraNegocioException {

	TransicaoDeContratoInvalidaException(StatusContrato atual, StatusContrato destino) {
		super("transicao-de-status-invalida", "O contrato " + atual.name().toLowerCase() + " não pode ficar "
				+ destino.name().toLowerCase() + ". Reabra-o antes.");
	}

}
