package br.com.juridora.processo;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Os advogados responsáveis pelo processo mudaram (HU15); só é publicado quando o conjunto muda. */
public record ProcessoAdvogadosAlteradosEvent(UUID tenantId, UUID processoId, Set<UUID> anteriores,
		Set<UUID> atuais, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {

	public ProcessoAdvogadosAlteradosEvent {
		anteriores = Set.copyOf(anteriores);
		atuais = Set.copyOf(atuais);
	}

}
