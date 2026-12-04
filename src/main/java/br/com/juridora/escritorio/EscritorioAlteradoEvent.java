package br.com.juridora.escritorio;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** O proprietário alterou os dados do escritório (hoje, só o nome). */
public record EscritorioAlteradoEvent(UUID tenantId, String nomeAnterior, String nomeNovo, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
