package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Os dados de uma audiência mudaram, inclusive a redesignação (HU27); só é publicado quando algo mudou de fato. */
public record ProcessoAudienciaAlteradaEvent(UUID tenantId, UUID processoId, UUID audienciaId, DadosAudiencia anteriores, DadosAudiencia atuais, UUID executadoPor, Instant ocorridoEm)
		implements EventoDominio {
}
