package br.com.juridora.escritorio.adaptador.entrada.web;

import br.com.juridora.escritorio.dominio.modelo.NomeEscritorio;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Corpo de {@code PUT /api/escritorio}: o nome do escritório. */
record AlterarEscritorioRequest(
		@Schema(example = "Silva & Souza Advogados")
		@NotBlank(message = "O nome do escritório é obrigatório.")
		@Size(max = NomeEscritorio.TAMANHO_MAXIMO, message = "O nome do escritório deve ter até {max} caracteres.")
		String nome) {
}
