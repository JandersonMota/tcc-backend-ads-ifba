package br.com.juridora.atividade.adaptador.entrada.web;

import io.swagger.v3.oas.annotations.media.Schema;

/** Corpo de {@code POST /api/atividades/{id}/comentarios} (HU29); o texto é conferido no agregado. */
record ComentarioRequest(
		@Schema(description = "Até 5.000 caracteres", example = "Cliente enviou os documentos por e-mail.")
		String texto) {
}
