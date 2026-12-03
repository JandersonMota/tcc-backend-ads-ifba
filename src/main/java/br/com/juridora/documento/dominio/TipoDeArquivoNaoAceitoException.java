package br.com.juridora.documento.dominio;

import br.com.juridora.compartilhado.excecao.ConteudoNaoSuportadoException;

/**
 * Extensão fora da lista ou conteúdo que não é do formato da extensão (415). A mensagem não diz
 * qual das duas, nem repete o nome enviado.
 */
public class TipoDeArquivoNaoAceitoException extends ConteudoNaoSuportadoException {

	public TipoDeArquivoNaoAceitoException() {
		super("tipo-de-arquivo-nao-aceito", "Tipo de arquivo não aceito. Aceitos: "
				+ TipoDeArquivo.extensoesAceitas() + ".");
	}

}
