package br.com.juridora.documento.dominio;

import br.com.juridora.compartilhado.excecao.ConteudoMuitoGrandeException;

/** O arquivo passa de {@link Documento#TAMANHO_MAXIMO} (413). */
public class ArquivoMuitoGrandeException extends ConteudoMuitoGrandeException {

	public ArquivoMuitoGrandeException() {
		super("arquivo-muito-grande",
				"O arquivo deve ter até " + Documento.TAMANHO_MAXIMO / (1024 * 1024) + " MB.");
	}

}
