package br.com.juridora.portabilidade.dominio;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Solicitação inexistente ou de outro escritório: respondem 404 (RN02). */
public class SolicitacaoNaoEncontradaException extends RecursoNaoEncontradoException {

	public SolicitacaoNaoEncontradaException() {
		super("solicitacao-nao-encontrada", "Solicitação de backup ou exportação não encontrada.");
	}

}
