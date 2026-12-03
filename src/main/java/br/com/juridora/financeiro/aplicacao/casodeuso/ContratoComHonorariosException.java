package br.com.juridora.financeiro.aplicacao.casodeuso;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * HU31: contrato com honorários não sai nem muda de cliente ou de processo; tire os honorários do
 * contrato (ou exclua-os) antes.
 */
public class ContratoComHonorariosException extends RegraNegocioException {

	private ContratoComHonorariosException(String mensagem) {
		super("contrato-com-honorarios", mensagem);
	}

	static ContratoComHonorariosException naExclusao() {
		return new ContratoComHonorariosException("O contrato tem honorários e não pode ser excluído."
				+ " Tire os honorários do contrato ou cancele-o.");
	}

	static ContratoComHonorariosException nosVinculos() {
		return new ContratoComHonorariosException("O contrato tem honorários e não pode mudar de cliente nem"
				+ " de processo. Tire os honorários do contrato antes.");
	}

}
