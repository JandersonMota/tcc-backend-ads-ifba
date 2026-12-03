package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um centro de custo sem uso foi excluído de vez (HU31). */
public record CentroCustoExcluidoEvent(UUID tenantId, UUID centroCustoId, String nome, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
