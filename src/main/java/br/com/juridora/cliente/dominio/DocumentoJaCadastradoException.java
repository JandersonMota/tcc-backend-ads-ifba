package br.com.juridora.cliente.dominio;

import br.com.juridora.compartilhado.excecao.ConflitoException;

/**
 * O CPF ou CNPJ já pertence a outro cliente do escritório, ativo ou desativado (RN10). Em
 * outro escritório o mesmo documento é permitido.
 */
public class DocumentoJaCadastradoException extends ConflitoException {

	public DocumentoJaCadastradoException() {
		super("documento-ja-cadastrado", "Já existe um cliente com este documento no escritório.");
	}

}
