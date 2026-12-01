package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * HU24: conta com pagamento não é cancelada nem excluída, e o valor dela não fica abaixo do que já
 * foi pago (decisão do autor em 01/12/2026). Estorne os pagamentos antes.
 */
public class ContaComPagamentosException extends RegraNegocioException {

	private ContaComPagamentosException(String mensagem) {
		super("conta-com-pagamentos", mensagem);
	}

	static ContaComPagamentosException naSaida() {
		return new ContaComPagamentosException("A conta tem pagamentos e não pode ser cancelada nem excluída."
				+ " Estorne os pagamentos antes.");
	}

	static ContaComPagamentosException noValor(Dinheiro pago) {
		return new ContaComPagamentosException("O valor da conta não pode ficar abaixo do que já foi pago (R$ "
				+ pago + ").");
	}

}
