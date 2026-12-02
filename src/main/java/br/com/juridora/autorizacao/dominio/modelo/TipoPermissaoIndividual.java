package br.com.juridora.autorizacao.dominio.modelo;

/** Exceção individual em relação ao grupo (HU30, RN06). */
public enum TipoPermissaoIndividual {

	/** Acrescenta a permissão às do grupo. */
	CONCEDIDA,

	/** Retira a permissão das do grupo. */
	REVOGADA

}
