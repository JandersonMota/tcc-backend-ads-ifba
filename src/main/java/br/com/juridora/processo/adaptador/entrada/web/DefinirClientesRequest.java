package br.com.juridora.processo.adaptador.entrada.web;

import java.util.Set;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Processo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corpo de {@code PUT /api/processos/{id}/clientes} (HU15): o conjunto completo, que substitui o
 * atual (lista vazia desvincula todos). IDs repetidos contam uma vez.
 */
record DefinirClientesRequest(
		@Schema(description = "IDs de clientes do escritório", example = "[\"0195f3c1-6f1e-7c3a-9b2d-1a2b3c4d5e6f\"]")
		@NotNull(message = "Os clientes são obrigatórios (use [] para nenhum).")
		@Size(max = Processo.MAXIMO_ENVOLVIDOS, message = "O processo pode ter até {max} clientes.")
		Set<@NotNull(message = "O ID do cliente não pode ser vazio.") UUID> clienteIds) {
}
