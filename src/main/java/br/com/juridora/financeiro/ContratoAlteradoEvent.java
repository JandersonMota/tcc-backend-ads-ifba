package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Os dados de um contrato mudaram (HU31); só é publicado quando algo mudou de fato. */
public record ContratoAlteradoEvent(UUID tenantId, UUID contratoId, DadosContrato anteriores,
		DadosContrato atuais, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
