package br.com.juridora.processo.aplicacao.casodeuso;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * RN09: o escritório já tem o máximo de processos do plano, qualquer que seja o status. Bloqueia
 * só o cadastro; consultar, editar, mudar o status e excluir continuam permitidos, e só a
 * exclusão libera vaga.
 */
public class LimiteDeProcessosAtingidoException extends RegraNegocioException {

	public LimiteDeProcessosAtingidoException(int limite) {
		super("limite-do-plano", "O plano do escritório permite até " + limite
				+ " processos. Para cadastrar outro processo, exclua um processo para liberar espaço.");
	}

}
