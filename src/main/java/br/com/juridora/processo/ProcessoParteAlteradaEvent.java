package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Os dados de uma parte do processo mudaram (HU15); só é publicado quando algo mudou de fato. */
public record ProcessoParteAlteradaEvent(UUID tenantId, UUID processoId, UUID parteId, DadosParte anteriores,
		DadosParte atuais, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
