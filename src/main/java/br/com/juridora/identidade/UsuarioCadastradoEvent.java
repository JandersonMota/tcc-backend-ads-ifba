package br.com.juridora.identidade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * Um usuário foi cadastrado no escritório: um membro (HU08) ou o proprietário, no cadastro do
 * escritório (HU05, quando {@code executadoPor} é ele mesmo). Nunca leva a senha.
 */
public record UsuarioCadastradoEvent(UUID tenantId, UUID usuarioId, String nome, String email, UUID grupoId,
		boolean proprietario, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
