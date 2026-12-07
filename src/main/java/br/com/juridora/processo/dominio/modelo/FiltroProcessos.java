package br.com.juridora.processo.dominio.modelo;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

/**
 * Filtro da lista de processos (HU14) e dos processos de um cliente (HU17).
 *
 * @param busca           trecho do número CNJ (com ou sem pontuação), da classe, do assunto ou do
 *                        nome de um cliente vinculado; {@code null} para não filtrar
 * @param status          {@code null} para todos os status
 * @param clienteId       só os processos em que o cliente está vinculado; {@code null} para não filtrar
 * @param clientesDaBusca clientes com a {@code busca} no nome (resolvidos pelo módulo cliente): a
 *                        busca também encontra os processos deles
 */
public record FiltroProcessos(String busca, StatusProcesso status, UUID clienteId, Set<UUID> clientesDaBusca) {

	public FiltroProcessos {
		busca = busca == null || busca.isBlank() ? null : busca.strip();
		clientesDaBusca = clientesDaBusca == null ? Set.of() : Set.copyOf(clientesDaBusca);
	}

	public FiltroProcessos(String busca, StatusProcesso status, UUID clienteId) {
		this(busca, status, clienteId, Set.of());
	}

	public FiltroProcessos(String busca, StatusProcesso status) {
		this(busca, status, null);
	}

	/** O mesmo filtro, restrito aos processos do cliente. */
	public FiltroProcessos doCliente(UUID cliente) {
		return new FiltroProcessos(busca, status, cliente, clientesDaBusca);
	}

	/** O mesmo filtro, com os clientes que têm a busca no nome. */
	public FiltroProcessos comClientesDaBusca(Collection<UUID> clientes) {
		return new FiltroProcessos(busca, status, clienteId, Set.copyOf(clientes));
	}

}
