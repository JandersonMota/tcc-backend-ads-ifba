package br.com.juridora.identidade.aplicacao;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** Quem configura as permissões não mexe nas próprias exceções: seria dar a si mesmo outras permissões (HU30). */
public class AutoAlteracaoDePermissoesException extends RegraNegocioException {

	public AutoAlteracaoDePermissoesException() {
		super("auto-alteracao-de-permissoes", "Você não pode alterar as suas próprias permissões.");
	}

}
