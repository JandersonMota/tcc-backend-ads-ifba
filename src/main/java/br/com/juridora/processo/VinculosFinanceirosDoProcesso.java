package br.com.juridora.processo;

import java.util.UUID;

/**
 * Porta que o {@code processo} oferece para saber se um processo tem registros no financeiro
 * (HU22, HU31): processo com honorário ou com contrato não é excluído, para não perder o histórico do que foi cobrado.
 * <p>
 * Os honorários pertencem ao {@code financeiro}, que implementa esta interface. Assim a
 * dependência continua no sentido {@code financeiro → processo}, sem ciclo.
 */
public interface VinculosFinanceirosDoProcesso {

	/**
	 * {@code true} se algum honorário do escritório da execução é do processo. Participa da
	 * transação de quem chama.
	 */
	boolean possuiHonorarios(UUID processoId);

	/**
	 * {@code true} se algum contrato do escritório da execução é do processo (HU31), em qualquer status.
	 * Participa da transação de quem chama.
	 */
	boolean possuiContratos(UUID processoId);

}
