package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** RN21: conta paga ou cancelada não é editada nem cancelada de novo (HU23). */
public class ContaNaoEditavelException extends RegraNegocioException {

	ContaNaoEditavelException(StatusConta status) {
		super("conta-nao-editavel", "A conta está " + status + " e não pode ser alterada.");
	}

}
