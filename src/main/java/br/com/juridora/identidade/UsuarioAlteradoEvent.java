package br.com.juridora.identidade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** O nome ou o e-mail (login) de um usuário mudou (HU08), com os valores antes e depois. */
public record UsuarioAlteradoEvent(UUID tenantId, UUID usuarioId, String nomeAnterior, String emailAnterior,
		String nomeNovo, String emailNovo, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
