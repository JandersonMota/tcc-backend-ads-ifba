package br.com.juridora.processo.dominio.modelo;

/**
 * Status gravado de um prazo do processo (HU27). "Vencido" não é status: é calculado na leitura
 * ({@link Prazo#vencido}), para o prazo pendente cuja data final já passou.
 */
public enum StatusPrazo {

	PENDENTE,
	CUMPRIDO,
	CANCELADO

}
