package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um centro de custo foi criado (HU31). */
public record CentroCustoCriadoEvent(UUID tenantId, UUID centroCustoId, String nome, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
