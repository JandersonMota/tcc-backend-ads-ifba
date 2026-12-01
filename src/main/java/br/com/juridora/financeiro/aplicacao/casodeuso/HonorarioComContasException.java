package br.com.juridora.financeiro.aplicacao.casodeuso;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * HU23: honorário com contas a receber (inclusive canceladas) não é excluído nem muda de cliente,
 * porque as contas são do cliente dele (decisão do autor em 01/12/2026).
 */
public class HonorarioComContasException extends RegraNegocioException {

	private HonorarioComContasException(String mensagem) {
		super("honorario-com-contas", mensagem);
	}

	static HonorarioComContasException naExclusao() {
		return new HonorarioComContasException("O honorário tem contas a receber e não pode ser excluído."
				+ " Exclua as contas antes.");
	}

	static HonorarioComContasException naTrocaDeCliente() {
		return new HonorarioComContasException("O honorário tem contas a receber e não pode mudar de cliente.");
	}

}
