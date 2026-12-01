package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Os dados de um honorário mudaram (HU22); só é publicado quando algo mudou de fato. */
public record HonorarioAlteradoEvent(UUID tenantId, UUID honorarioId, DadosHonorario anteriores,
		DadosHonorario atuais, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
