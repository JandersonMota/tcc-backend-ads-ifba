package br.com.juridora.processo;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Os clientes vinculados ao processo mudaram (HU15); só é publicado quando o conjunto muda. */
public record ProcessoClientesAlteradosEvent(UUID tenantId, UUID processoId, Set<UUID> anteriores,
		Set<UUID> atuais, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {

	public ProcessoClientesAlteradosEvent {
		anteriores = Set.copyOf(anteriores);
		atuais = Set.copyOf(atuais);
	}

}
