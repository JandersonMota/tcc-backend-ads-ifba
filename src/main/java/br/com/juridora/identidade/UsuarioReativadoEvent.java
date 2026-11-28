package br.com.juridora.identidade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um usuário desativado voltou a ter acesso (HU08). */
public record UsuarioReativadoEvent(UUID tenantId, UUID usuarioId, UUID executadoPor, Instant ocorridoEm)
		implements EventoDominio {
}
