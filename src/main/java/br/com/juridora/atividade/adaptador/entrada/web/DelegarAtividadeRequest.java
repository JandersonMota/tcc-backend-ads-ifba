package br.com.juridora.atividade.adaptador.entrada.web;

import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Corpo de {@code POST /api/atividades/{id}/delegar} (HU19). */
record DelegarAtividadeRequest(
		@Schema(description = "Usuário ativo do escritório, de qualquer grupo")
		@NotNull(message = "Informe o novo responsável (responsavelId).")
		UUID responsavelId) {
}
