package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * HU25: a receita ou a despesa gerada por um pagamento de conta (RN19) não é editada nem excluída
 * pelas rotas dos lançamentos; ela sai pelo estorno do pagamento (decisão do autor em 01/12/2026).
 */
public class LancamentoDePagamentoException extends RegraNegocioException {

	LancamentoDePagamentoException() {
		super("lancamento-de-pagamento", "Este lançamento foi gerado pelo pagamento de uma conta e não pode ser"
				+ " alterado nem excluído aqui. Estorne o pagamento na conta.");
	}

}
