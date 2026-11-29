package br.com.juridora.cliente.aplicacao;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/** RN13: cliente vinculado a processo não sai; pode ser desativado, ou desvinculado antes. */
public class ClienteVinculadoAProcessoException extends RegraNegocioException {

	public ClienteVinculadoAProcessoException() {
		super("cliente-vinculado-a-processo", "O cliente está vinculado a processo e não pode ser excluído."
				+ " Desvincule-o dos processos ou desative-o.");
	}

}
