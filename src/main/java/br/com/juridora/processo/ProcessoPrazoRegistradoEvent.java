package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um prazo foi agendado no processo (HU27). */
public record ProcessoPrazoRegistradoEvent(UUID tenantId, UUID processoId, UUID prazoId, DadosPrazo dados, UUID executadoPor, Instant ocorridoEm)
		implements EventoDominio {
}
