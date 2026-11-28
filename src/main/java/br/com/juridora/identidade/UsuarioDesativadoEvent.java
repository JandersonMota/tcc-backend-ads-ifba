package br.com.juridora.identidade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um usuário ativo foi desativado e perdeu o acesso (HU08). */
public record UsuarioDesativadoEvent(UUID tenantId, UUID usuarioId, UUID executadoPor, Instant ocorridoEm)
		implements EventoDominio {
}
