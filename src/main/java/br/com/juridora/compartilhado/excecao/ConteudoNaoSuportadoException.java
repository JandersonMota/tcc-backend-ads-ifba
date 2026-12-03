package br.com.juridora.compartilhado.excecao;

/** O formato do conteúdo enviado não é aceito, como um tipo de arquivo fora da lista (HTTP 415). */
public abstract class ConteudoNaoSuportadoException extends NegocioException {

	protected ConteudoNaoSuportadoException(String tipo, String mensagem) {
		super(tipo, mensagem);
	}

}
