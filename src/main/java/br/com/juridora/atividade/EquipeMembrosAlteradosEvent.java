package br.com.juridora.atividade;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Os membros de uma equipe mudaram (HU28); só é publicado quando o conjunto mudou de fato. */
public record EquipeMembrosAlteradosEvent(UUID tenantId, UUID equipeId, Set<UUID> anteriores, Set<UUID> atuais,
		UUID executadoPor, Instant ocorridoEm) implements EventoDominio {

	public EquipeMembrosAlteradosEvent {
		anteriores = Set.copyOf(anteriores);
		atuais = Set.copyOf(atuais);
	}

}
