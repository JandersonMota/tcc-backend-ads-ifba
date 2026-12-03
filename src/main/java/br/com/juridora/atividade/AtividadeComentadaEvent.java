package br.com.juridora.atividade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * Alguém comentou na atividade (HU29). Consumido pela auditoria, que alimenta o histórico da
 * atividade, e pela notificação ao responsável (HU34).
 *
 * @param autorId       quem comentou
 * @param responsavelId o responsável pela atividade quando o comentário foi feito ({@code null} na
 *                      fila de uma equipe, HU28)
 */
public record AtividadeComentadaEvent(UUID tenantId, UUID atividadeId, String titulo, UUID comentarioId,
		String texto, UUID autorId, UUID responsavelId, Instant ocorridoEm) implements EventoDominio {
}
