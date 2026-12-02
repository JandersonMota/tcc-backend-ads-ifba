package br.com.juridora.identidade.dominio;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * RN04: o proprietário tem sempre todas as permissões, então não recebe permissões individuais
 * (HU30, 422).
 */
public class PermissoesDoProprietarioException extends RegraNegocioException {

	public PermissoesDoProprietarioException() {
		super("permissoes-do-proprietario",
				"O proprietário tem todas as permissões e não recebe permissões individuais.");
	}

}
