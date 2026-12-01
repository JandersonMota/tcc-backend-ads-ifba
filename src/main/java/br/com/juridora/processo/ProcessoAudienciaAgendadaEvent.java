package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma audiência foi agendada no processo (HU27). */
public record ProcessoAudienciaAgendadaEvent(UUID tenantId, UUID processoId, UUID audienciaId, DadosAudiencia dados, UUID executadoPor, Instant ocorridoEm)
		implements EventoDominio {
}
