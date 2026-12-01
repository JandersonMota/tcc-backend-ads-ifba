package br.com.juridora.cliente;

import java.util.UUID;

/**
 * Porta que o {@code cliente} oferece para saber se um cliente tem registros no financeiro
 * (HU22): cliente com honorário não é excluído, para não perder o histórico do que foi cobrado.
 * <p>
 * Os honorários pertencem ao {@code financeiro}, que implementa esta interface. Assim a
 * dependência continua no sentido {@code financeiro → cliente}, sem ciclo, como a
 * {@link VinculosDoCliente} (RN13).
 */
public interface VinculosFinanceirosDoCliente {

	/**
	 * {@code true} se algum honorário do escritório da execução é do cliente. Participa da
	 * transação de quem chama.
	 */
	boolean possuiHonorarios(UUID clienteId);

}
