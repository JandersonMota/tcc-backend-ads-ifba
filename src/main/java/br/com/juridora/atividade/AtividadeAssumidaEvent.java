package br.com.juridora.atividade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * Um membro da equipe assumiu a atividade que estava na fila dela (HU28) e passou a ser o
 * responsável. Consumido pela auditoria.
 *
 * @param responsavelId quem assumiu (é também quem executou)
 */
public record AtividadeAssumidaEvent(UUID tenantId, UUID atividadeId, String titulo, UUID equipeId,
		UUID responsavelId, Instant ocorridoEm) implements EventoDominio {
}
