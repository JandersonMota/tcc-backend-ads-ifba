package br.com.juridora.documento.dominio;

/** A que o documento está anexado (HU33, RF36): o dono, referenciado só pelo ID. */
public enum TipoVinculo {

	CLIENTE,
	PROCESSO,
	ATIVIDADE,
	/** O contrato com o cliente (HU31), como o arquivo assinado. */
	CONTRATO

}
