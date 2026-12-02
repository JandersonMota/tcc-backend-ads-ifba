package br.com.juridora.atividade.aplicacao.casodeuso;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** A equipe tem atividade na fila, sem responsável, e não pode ser excluída (HU28, 422). */
public class EquipeComAtividadesNaFilaException extends RegraNegocioException {

	EquipeComAtividadesNaFilaException() {
		super("equipe-com-atividades-na-fila", "A equipe tem atividades na fila, sem responsável. "
				+ "Delegue-as ou peça que um membro as assuma antes de excluir a equipe.");
	}

}
