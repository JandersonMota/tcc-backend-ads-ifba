package br.com.juridora.cliente.dominio;

/**
 * Estado civil do cliente pessoa física, para a qualificação nas peças (CPC, art. 319, II).
 * {@link #UNIAO_ESTAVEL} não é estado civil no Código Civil, mas o CPC pede que a união
 * estável seja informada, então ela entra na lista.
 */
public enum EstadoCivil {
	SOLTEIRO,
	CASADO,
	SEPARADO,
	DIVORCIADO,
	VIUVO,
	UNIAO_ESTAVEL
}
