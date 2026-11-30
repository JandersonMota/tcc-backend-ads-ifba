package br.com.juridora.processo.aplicacao.consulta;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/**
 * Cliente inexistente ou de outro escritório ao listar os processos dele (HU17). Mesmo tipo de
 * problema do módulo cliente ({@code cliente-nao-encontrado}), para quem consome a API.
 */
public class ClienteNaoEncontradoException extends RecursoNaoEncontradoException {

	public ClienteNaoEncontradoException() {
		super("cliente-nao-encontrado", "Cliente não encontrado.");
	}

}
