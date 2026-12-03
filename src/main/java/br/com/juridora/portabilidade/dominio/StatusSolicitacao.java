package br.com.juridora.portabilidade.dominio;

/**
 * {@code PENDENTE} → {@code EM_ANDAMENTO} → {@code CONCLUIDA} (o arquivo pode ser baixado) →
 * {@code EXPIRADA} (o arquivo foi apagado); ou {@code FALHOU}.
 */
public enum StatusSolicitacao {

	PENDENTE,

	EM_ANDAMENTO,

	CONCLUIDA,

	FALHOU,

	EXPIRADA;

	/** Ainda sendo gerada: o escritório não pede outra ao mesmo tempo. */
	public boolean emAndamento() {
		return this == PENDENTE || this == EM_ANDAMENTO;
	}

}
