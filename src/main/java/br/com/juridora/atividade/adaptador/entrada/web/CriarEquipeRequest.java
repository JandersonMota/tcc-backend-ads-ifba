package br.com.juridora.atividade.adaptador.entrada.web;

import java.util.Set;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

/** Corpo de {@code POST /api/equipes} (HU28); os limites são conferidos no agregado. */
record CriarEquipeRequest(
		@Schema(description = "Até 100 caracteres, único no escritório", example = "Equipe Trabalhista")
		String nome,
		@Schema(description = "Até 500 caracteres")
		String descricao,
		@Schema(description = "Usuários ativos do escritório; ausente = nenhum")
		Set<UUID> membroIds) {
}
