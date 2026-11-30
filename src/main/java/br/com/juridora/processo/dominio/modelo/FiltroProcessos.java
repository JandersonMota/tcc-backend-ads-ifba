package br.com.juridora.processo.dominio.modelo;

import java.util.UUID;

/**
 * Filtro da lista de processos (HU14) e dos processos de um cliente (HU17).
 *
 * @param busca     trecho do número CNJ (com ou sem pontuação), da classe ou do assunto; {@code null} para não filtrar
 * @param status    {@code null} para todos os status
 * @param clienteId só os processos em que o cliente está vinculado; {@code null} para não filtrar
 */
public record FiltroProcessos(String busca, StatusProcesso status, UUID clienteId) {

	public FiltroProcessos {
		busca = busca == null || busca.isBlank() ? null : busca.strip();
	}

	public FiltroProcessos(String busca, StatusProcesso status) {
		this(busca, status, null);
	}

	/** O mesmo filtro, restrito aos processos do cliente. */
	public FiltroProcessos doCliente(UUID cliente) {
		return new FiltroProcessos(busca, status, cliente);
	}

}
