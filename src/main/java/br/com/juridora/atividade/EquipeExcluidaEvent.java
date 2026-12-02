package br.com.juridora.atividade;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * Uma equipe foi excluída (HU28), com o que ela tinha. As atividades que estavam nela (já com
 * responsável) ficaram sem equipe.
 *
 * @param atividadesDesvinculadas quantas atividades perderam a equipe
 */
public record EquipeExcluidaEvent(UUID tenantId, UUID equipeId, String nome, String descricao, Set<UUID> membroIds,
		int atividadesDesvinculadas, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {

	public EquipeExcluidaEvent {
		membroIds = Set.copyOf(membroIds);
	}

}
