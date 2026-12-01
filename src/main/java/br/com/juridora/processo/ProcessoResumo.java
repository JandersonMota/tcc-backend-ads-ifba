package br.com.juridora.processo;

import java.util.Set;
import java.util.UUID;

/**
 * Processo como os outros módulos o veem (HU18).
 *
 * @param numeroCnj  número formatado ({@code NNNNNNN-DD.AAAA.J.TR.OOOO})
 * @param status     {@code ATIVO}, {@code SUSPENSO} ou {@code DESATIVADO}
 * @param clienteIds clientes vinculados ao processo (HU15), para quem precisa conferir que o
 *                   cliente é do processo (honorários, HU22)
 */
public record ProcessoResumo(UUID id, String numeroCnj, String status, Set<UUID> clienteIds) {

	public ProcessoResumo {
		clienteIds = clienteIds == null ? Set.of() : Set.copyOf(clienteIds);
	}

	/** Resumo sem os clientes. */
	public ProcessoResumo(UUID id, String numeroCnj, String status) {
		this(id, numeroCnj, status, Set.of());
	}

	public boolean desativado() {
		return "DESATIVADO".equals(status);
	}

	/** O cliente está vinculado ao processo? */
	public boolean temCliente(UUID clienteId) {
		return clienteIds.contains(clienteId);
	}

}
