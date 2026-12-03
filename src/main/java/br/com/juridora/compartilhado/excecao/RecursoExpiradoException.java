package br.com.juridora.compartilhado.excecao;

/** O recurso existiu, mas não está mais disponível, como um arquivo que expirou (HTTP 410). */
public abstract class RecursoExpiradoException extends NegocioException {

	protected RecursoExpiradoException(String tipo, String mensagem) {
		super(tipo, mensagem);
	}

}
