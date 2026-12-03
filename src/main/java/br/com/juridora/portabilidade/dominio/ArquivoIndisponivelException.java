package br.com.juridora.portabilidade.dominio;

import br.com.juridora.compartilhado.excecao.ConflitoException;

/** O arquivo ainda está sendo gerado ou a geração falhou: não há o que baixar. */
public class ArquivoIndisponivelException extends ConflitoException {

	public ArquivoIndisponivelException() {
		super("arquivo-indisponivel", "O arquivo não está pronto: confira a situação da solicitação.");
	}

}
