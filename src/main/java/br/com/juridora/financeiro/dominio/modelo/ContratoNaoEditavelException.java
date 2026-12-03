package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** HU31: contrato encerrado ou cancelado não é editado; reabra-o antes. */
public class ContratoNaoEditavelException extends RegraNegocioException {

	ContratoNaoEditavelException(StatusContrato status) {
		super("contrato-nao-editavel", "O contrato está " + status.name().toLowerCase()
				+ " e não pode ser editado. Reabra-o antes.");
	}

}
