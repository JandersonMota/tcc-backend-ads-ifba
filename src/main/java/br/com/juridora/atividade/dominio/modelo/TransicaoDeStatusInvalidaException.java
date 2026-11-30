package br.com.juridora.atividade.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** A ação não vale para o status atual da atividade (HU20, RN15); ex.: retomar uma cancelada. */
public class TransicaoDeStatusInvalidaException extends RegraNegocioException {

	public TransicaoDeStatusInvalidaException(AcaoDeStatus acao, StatusAtividade atual) {
		super("transicao-de-status-invalida",
				"Não é possível " + acao.verbo() + " uma atividade com status " + atual.name() + ".");
	}

}
