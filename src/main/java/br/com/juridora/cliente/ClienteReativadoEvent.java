package br.com.juridora.cliente;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um cliente desativado voltou para os ativos (HU13). */
public record ClienteReativadoEvent(UUID tenantId, UUID clienteId, UUID executadoPor, Instant ocorridoEm)
		implements EventoDominio {
}
