package br.com.juridora.portabilidade.dominio;

import br.com.juridora.compartilhado.excecao.RecursoExpiradoException;

/** O arquivo passou do prazo e foi apagado: peça outro. */
public class ArquivoExpiradoException extends RecursoExpiradoException {

	public ArquivoExpiradoException() {
		super("arquivo-expirado", "O arquivo expirou. Peça um novo backup ou exportação.");
	}

}
