package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * O status de um processo mudou (HU14): {@code ATIVO}, {@code SUSPENSO} ou {@code DESATIVADO}.
 * Só é publicado quando o status muda de fato.
 */
public record ProcessoStatusAlteradoEvent(UUID tenantId, UUID processoId, String statusAnterior,
		String statusNovo, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
