package br.com.juridora.processo.dominio.modelo;

/** Tipo da audiência (HU27, RF17), pelos atos previstos no CPC e na CLT; o resto é {@code OUTRA}. */
public enum TipoAudiencia {

	CONCILIACAO,
	MEDIACAO,
	INSTRUCAO,
	JULGAMENTO,
	INSTRUCAO_E_JULGAMENTO,
	UNA,
	JUSTIFICACAO,
	OUTRA

}
