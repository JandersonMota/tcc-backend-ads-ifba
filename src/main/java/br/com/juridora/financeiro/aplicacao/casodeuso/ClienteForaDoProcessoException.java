package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * O honorário de um processo é cobrado de um dos clientes do processo (HU22, decisão do autor em
 * 30/11/2026): o cliente informado não está vinculado ao processo informado.
 */
public class ClienteForaDoProcessoException extends RegraNegocioException {

	ClienteForaDoProcessoException(UUID clienteId, UUID processoId) {
		super("cliente-fora-do-processo", "O cliente " + clienteId + " não está vinculado ao processo " + processoId
				+ ". Vincule-o ao processo antes de registrar o honorário.");
	}

}
