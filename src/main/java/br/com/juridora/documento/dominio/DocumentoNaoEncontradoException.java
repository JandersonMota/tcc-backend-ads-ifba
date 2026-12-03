package br.com.juridora.documento.dominio;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/** Documento inexistente, de outro dono ou de outro escritório (RN02: respondem 404). */
public class DocumentoNaoEncontradoException extends RecursoNaoEncontradoException {

	public DocumentoNaoEncontradoException() {
		super("documento-nao-encontrado", "Documento não encontrado.");
	}

}
