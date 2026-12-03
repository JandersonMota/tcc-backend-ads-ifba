package br.com.juridora.atividade;

import java.util.Set;
import java.util.UUID;

/**
 * Resumo de uma equipe para outros módulos (notificações, HU34).
 *
 * @param membroIds os membros, ativos e desativados (a identidade diz quem está ativo)
 */
public record EquipeResumo(UUID id, String nome, Set<UUID> membroIds) {

	public EquipeResumo {
		membroIds = membroIds == null ? Set.of() : Set.copyOf(membroIds);
	}

}
