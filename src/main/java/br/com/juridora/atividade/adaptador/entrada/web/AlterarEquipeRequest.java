package br.com.juridora.atividade.adaptador.entrada.web;

import io.swagger.v3.oas.annotations.media.Schema;

/** Corpo de {@code PUT /api/equipes/{id}} (HU28); os membros mudam por {@code PUT /membros}. */
record AlterarEquipeRequest(
		@Schema(description = "Até 100 caracteres, único no escritório")
		String nome,
		@Schema(description = "Até 500 caracteres; ausente apaga")
		String descricao) {
}
