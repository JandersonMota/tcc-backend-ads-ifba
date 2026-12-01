package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma audiência foi realizada, cancelada ou reaberta (HU27); só é publicado quando o status mudou. */
public record ProcessoAudienciaStatusAlteradoEvent(UUID tenantId, UUID processoId, UUID audienciaId, String statusAnterior, String statusAtual, UUID executadoPor, Instant ocorridoEm)
		implements EventoDominio {
}
