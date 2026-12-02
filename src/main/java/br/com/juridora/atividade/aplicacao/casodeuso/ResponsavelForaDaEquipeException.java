package br.com.juridora.atividade.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** Delegação à equipe e a um responsável que não é membro dela (HU28). */
public class ResponsavelForaDaEquipeException extends RegraNegocioException {

	ResponsavelForaDaEquipeException(UUID usuarioId, UUID equipeId) {
		super("responsavel-fora-da-equipe", "O usuário " + usuarioId + " não é membro da equipe " + equipeId + ".");
	}

}
