package br.com.juridora.cliente.aplicacao;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * RN09: o escritório já tem o máximo de clientes do plano, contando ativos e desativados.
 * Bloqueia só o cadastro; consultar, editar, desativar, reativar e excluir continuam
 * permitidos, e só a exclusão libera vaga.
 */
public class LimiteDeClientesAtingidoException extends RegraNegocioException {

	public LimiteDeClientesAtingidoException(int limite) {
		super("limite-do-plano", "O plano do escritório permite até " + limite
				+ " clientes. Para cadastrar outro cliente, exclua um cliente para liberar espaço.");
	}

}
