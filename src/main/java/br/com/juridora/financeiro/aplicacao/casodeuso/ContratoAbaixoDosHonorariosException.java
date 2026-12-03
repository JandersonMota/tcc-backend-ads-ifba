package br.com.juridora.financeiro.aplicacao.casodeuso;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;

/** HU31: o valor do contrato não fica abaixo da soma dos honorários dele. */
public class ContratoAbaixoDosHonorariosException extends RegraNegocioException {

	ContratoAbaixoDosHonorariosException(Dinheiro somaDosHonorarios) {
		super("contrato-abaixo-dos-honorarios", "O valor do contrato não pode ficar abaixo da soma dos"
				+ " honorários dele (R$ " + somaDosHonorarios + "). Ajuste os honorários antes.");
	}

}
