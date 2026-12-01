package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um honorário foi excluído de vez (HU22); leva os dados que ele tinha. */
public record HonorarioExcluidoEvent(UUID tenantId, UUID honorarioId, DadosHonorario dados, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
