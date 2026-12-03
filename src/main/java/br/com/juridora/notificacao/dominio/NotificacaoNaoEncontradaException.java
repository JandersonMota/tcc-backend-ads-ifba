package br.com.juridora.notificacao.dominio;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Notificação inexistente, de outro usuário ou de outro escritório: respondem 404 (RN02). */
public class NotificacaoNaoEncontradaException extends RecursoNaoEncontradoException {

	public NotificacaoNaoEncontradaException() {
		super("notificacao-nao-encontrada", "Notificação não encontrada.");
	}

}
