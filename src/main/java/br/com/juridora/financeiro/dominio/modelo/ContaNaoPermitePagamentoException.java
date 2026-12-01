package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** RN21: conta paga ou cancelada não recebe pagamento (HU24). */
public class ContaNaoPermitePagamentoException extends RegraNegocioException {

	ContaNaoPermitePagamentoException(StatusConta status) {
		super("conta-nao-permite-pagamento", "A conta está " + status + " e não recebe pagamento.");
	}

}
