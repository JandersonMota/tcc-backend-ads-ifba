package br.com.juridora.cliente;

import java.util.UUID;

/**
 * Porta que o {@code cliente} oferece para saber se um cliente tem registros no financeiro: cliente
 * com honorário (HU22), com conta a receber (HU23) ou com contrato (HU31) não é excluído, para não
 * perder o histórico do que foi cobrado.
 * <p>
 * Honorários e contas pertencem ao {@code financeiro}, que implementa esta interface. Assim a
 * dependência continua no sentido {@code financeiro → cliente}, sem ciclo, como a
 * {@link VinculosDoCliente} (RN13).
 */
public interface VinculosFinanceirosDoCliente {

	/**
	 * {@code true} se algum honorário do escritório da execução é do cliente. Participa da
	 * transação de quem chama.
	 */
	boolean possuiHonorarios(UUID clienteId);

	/**
	 * {@code true} se alguma conta a receber do escritório da execução é do cliente, inclusive
	 * cancelada. Participa da transação de quem chama.
	 */
	boolean possuiContasAReceber(UUID clienteId);

	/**
	 * {@code true} se algum contrato do escritório da execução é do cliente (HU31), em qualquer status.
	 * Participa da transação de quem chama.
	 */
	boolean possuiContratos(UUID clienteId);

}
