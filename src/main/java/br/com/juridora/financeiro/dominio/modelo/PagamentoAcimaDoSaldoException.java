package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** RN20: a soma dos pagamentos não passa do valor da conta (HU24). */
public class PagamentoAcimaDoSaldoException extends RegraNegocioException {

	PagamentoAcimaDoSaldoException(Dinheiro saldo) {
		super("pagamento-acima-do-saldo", "O pagamento passa do saldo da conta (R$ " + saldo + ").");
	}

}
