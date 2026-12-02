package br.com.juridora.atividade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * Alguém comentou na atividade (HU29). Consumido pela auditoria, que alimenta o histórico da
 * atividade, e, quando existir, pela notificação (HU34).
 *
 * @param autorId quem comentou
 */
public record AtividadeComentadaEvent(UUID tenantId, UUID atividadeId, String titulo, UUID comentarioId,
		String texto, UUID autorId, Instant ocorridoEm) implements EventoDominio {
}
