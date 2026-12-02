package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um centro de custo foi renomeado (HU31); só é publicado quando o nome mudou de fato. */
public record CentroCustoRenomeadoEvent(UUID tenantId, UUID centroCustoId, String nomeAnterior, String nome,
		UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
