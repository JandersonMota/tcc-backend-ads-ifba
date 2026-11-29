package br.com.juridora.cliente;

import java.util.UUID;

/**
 * Porta que o {@code cliente} oferece para saber se um cliente está vinculado a algum processo
 * (RN13, HU15).
 * <p>
 * Os vínculos pertencem ao {@code processo}, que implementa esta interface. Assim a dependência
 * continua no sentido {@code processo → cliente}, sem ciclo.
 */
public interface VinculosDoCliente {

	/**
	 * {@code true} se algum processo do escritório da execução, em qualquer status, tem o cliente.
	 * Participa da transação de quem chama.
	 */
	boolean possuiProcessos(UUID clienteId);

}
