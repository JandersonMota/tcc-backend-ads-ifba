package br.com.juridora.atividade.adaptador.entrada.web;

import java.util.Set;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

/** Corpo de {@code PUT /api/equipes/{id}/membros} (HU28): o conjunto inteiro, {@code []} retira todos. */
record DefinirMembrosRequest(
		@Schema(description = "Usuários do escritório; os novos precisam estar ativos")
		Set<UUID> membroIds) {
}
