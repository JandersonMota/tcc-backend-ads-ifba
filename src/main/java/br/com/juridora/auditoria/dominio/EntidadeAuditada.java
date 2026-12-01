package br.com.juridora.auditoria.dominio;

/** Tipo de registro afetado por uma operação auditada (coluna {@code entidade}). */
public enum EntidadeAuditada {

	ESCRITORIO,
	USUARIO,
	GRUPO,
	CLIENTE,
	PROCESSO,
	ATIVIDADE,
	HONORARIO,
	CONTA_RECEBER,
	CONTA_PAGAR,
	RECEITA,
	DESPESA

}
