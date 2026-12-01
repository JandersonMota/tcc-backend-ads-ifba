package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um honorário foi registrado (HU22). */
public record HonorarioRegistradoEvent(UUID tenantId, UUID honorarioId, DadosHonorario dados, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
