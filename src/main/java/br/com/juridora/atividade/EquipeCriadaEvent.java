package br.com.juridora.atividade;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma equipe foi criada (HU28). Consumido pela auditoria. */
public record EquipeCriadaEvent(UUID tenantId, UUID equipeId, String nome, String descricao, Set<UUID> membroIds,
		UUID executadoPor, Instant ocorridoEm) implements EventoDominio {

	public EquipeCriadaEvent {
		membroIds = Set.copyOf(membroIds);
	}

}
