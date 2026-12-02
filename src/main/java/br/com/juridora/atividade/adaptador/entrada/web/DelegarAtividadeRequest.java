package br.com.juridora.atividade.adaptador.entrada.web;

import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Corpo de {@code POST /api/atividades/{id}/delegar} (HU19, HU28): o responsável, a equipe ou os
 * dois. Sem nenhum, 400 (conferido no agregado).
 */
record DelegarAtividadeRequest(
		@Schema(description = "Usuário ativo do escritório, de qualquer grupo; com equipeId, membro da equipe. "
				+ "Sem ele, a atividade vai para a fila da equipe.")
		UUID responsavelId,
		@Schema(description = "Equipe do escritório (HU28). Sem ela, a atividade sai da equipe em que estava.")
		UUID equipeId) {
}
