package br.com.juridora.cliente;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um cliente ativo foi desativado e saiu da lista padrão; continua contando no limite do plano (HU13, RN09). */
public record ClienteDesativadoEvent(UUID tenantId, UUID clienteId, UUID executadoPor, Instant ocorridoEm)
		implements EventoDominio {
}
