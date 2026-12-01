package br.com.juridora.financeiro.aplicacao.casodeuso;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;

/**
 * HU23: o valor total do honorário não fica abaixo da soma das contas a receber não canceladas
 * dele (decisão do autor em 01/12/2026).
 */
public class HonorarioAbaixoDasContasException extends RegraNegocioException {

	HonorarioAbaixoDasContasException(Dinheiro somaDasContas) {
		super("honorario-abaixo-das-contas", "O valor do honorário não pode ficar abaixo da soma das contas"
				+ " a receber dele (R$ " + somaDasContas + "). Cancele ou ajuste as contas antes.");
	}

}
