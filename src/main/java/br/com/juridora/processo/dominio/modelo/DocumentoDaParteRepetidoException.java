package br.com.juridora.processo.dominio.modelo;

import br.com.juridora.compartilhado.excecao.ConflitoException;

/** O CPF ou CNPJ já pertence a outra parte do mesmo processo (HU15). Em outro processo é permitido. */
public class DocumentoDaParteRepetidoException extends ConflitoException {

	public DocumentoDaParteRepetidoException() {
		super("documento-da-parte-repetido", "Já existe uma parte com este documento no processo.");
	}

}
