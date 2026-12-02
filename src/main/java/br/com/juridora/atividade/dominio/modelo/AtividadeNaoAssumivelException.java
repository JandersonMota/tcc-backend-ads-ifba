package br.com.juridora.atividade.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * A atividade não está na fila de uma equipe (HU28): não foi delegada a uma equipe ou outro
 * membro já a assumiu. Passá-la adiante é delegar, com {@code ATIVIDADE_DELEGAR}.
 */
public class AtividadeNaoAssumivelException extends RegraNegocioException {

	private AtividadeNaoAssumivelException(String mensagem) {
		super("atividade-nao-assumivel", mensagem);
	}

	static AtividadeNaoAssumivelException semEquipe() {
		return new AtividadeNaoAssumivelException("A atividade não foi delegada a uma equipe.");
	}

	static AtividadeNaoAssumivelException jaAssumida() {
		return new AtividadeNaoAssumivelException("A atividade já tem um responsável.");
	}

}
