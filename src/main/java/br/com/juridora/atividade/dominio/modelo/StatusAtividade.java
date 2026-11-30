package br.com.juridora.atividade.dominio.modelo;

/**
 * Status da atividade (RF20, RN15). Toda atividade nasce {@link #A_FAZER} (HU18); as transições
 * são da HU20.
 */
public enum StatusAtividade {

	A_FAZER,
	EM_ANDAMENTO,
	CONCLUIDA,
	REFAZER,
	BLOQUEADA,
	CANCELADA

}
