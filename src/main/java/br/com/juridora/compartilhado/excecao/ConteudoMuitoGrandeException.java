package br.com.juridora.compartilhado.excecao;

/** O conteúdo enviado passa do tamanho aceito, como um arquivo grande demais (HTTP 413). */
public abstract class ConteudoMuitoGrandeException extends NegocioException {

	protected ConteudoMuitoGrandeException(String tipo, String mensagem) {
		super(tipo, mensagem);
	}

}
