package br.com.juridora.atividade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * A atividade passou para outro responsável ou equipe (HU19, HU28); só é publicado quando algo
 * mudou de fato. Consumido pela auditoria e, quando existir, pela notificação ao responsável
 * (RN17) ou aos membros da equipe.
 *
 * @param responsavelAnterior {@code null} se a atividade estava na fila de uma equipe
 * @param responsavelId       {@code null} se a atividade foi para a fila da equipe
 * @param equipeAnterior      {@code null} se a atividade não era de equipe
 * @param equipeId            {@code null} se a atividade foi delegada só a um usuário
 * @param delegadoPor         quem delegou
 */
public record AtividadeDelegadaEvent(UUID tenantId, UUID atividadeId, String titulo, UUID responsavelAnterior,
		UUID responsavelId, UUID equipeAnterior, UUID equipeId, UUID delegadoPor, Instant ocorridoEm)
		implements EventoDominio {
}
