package br.com.juridora.atividade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * A atividade passou para outro responsável (HU19, RF19); só é publicado quando o responsável
 * mudou de fato. Consumido pela auditoria e, quando existir, pela notificação ao responsável (RN17).
 *
 * @param delegadoPor quem delegou
 */
public record AtividadeDelegadaEvent(UUID tenantId, UUID atividadeId, String titulo, UUID responsavelAnterior,
		UUID responsavelId, UUID delegadoPor, Instant ocorridoEm) implements EventoDominio {
}
