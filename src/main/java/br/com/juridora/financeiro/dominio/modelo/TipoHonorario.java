package br.com.juridora.financeiro.dominio.modelo;

/**
 * Forma de cobrança combinada com o cliente (RF25). O honorário guarda o valor total; as parcelas
 * e etapas, com vencimento, viram contas a receber (HU23), ligadas ao honorário pelo ID.
 */
public enum TipoHonorario {

	/** Valor único. */
	FIXO,

	/** Valor total dividido em parcelas. */
	PARCELADO,

	/** Valor total cobrado conforme as etapas do serviço (ex.: inicial, sentença, recurso). */
	POR_ETAPA

}
