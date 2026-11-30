package br.com.juridora.atividade.adaptador.entrada.web;

import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.atividade.aplicacao.comando.SalvarAtividadeComando;
import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.Prioridade;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corpo de {@code POST /api/atividades} e {@code PUT /api/atividades/{id}} (HU18). A edição
 * substitui os dados inteiros: cliente ou processo ausente desvincula. Status e responsável não
 * vêm aqui (HU19, HU20).
 */
record AtividadeRequest(
		@Schema(example = "Protocolar contestação")
		@NotBlank(message = "O título da atividade é obrigatório.")
		@Size(max = Atividade.TAMANHO_TITULO, message = "O título da atividade deve ter até {max} caracteres.")
		String titulo,

		@Size(max = Atividade.TAMANHO_DESCRICAO, message = "A descrição da atividade deve ter até {max} caracteres.")
		String descricao,

		@Schema(description = "Texto livre", example = "Petição")
		@Size(max = Atividade.TAMANHO_TIPO, message = "O tipo da atividade deve ter até {max} caracteres.")
		String tipo,

		@Schema(description = "ALTA, MEDIA ou BAIXA; MEDIA se ausente", example = "ALTA")
		Prioridade prioridade,

		@Schema(description = "Data limite; opcional", example = "2026-12-05")
		LocalDate prazo,

		@Schema(description = "Cliente ativo do escritório; opcional")
		UUID clienteId,

		@Schema(description = "Processo não desativado do escritório; opcional")
		UUID processoId) {

	SalvarAtividadeComando paraComando() {
		return new SalvarAtividadeComando(titulo, descricao, tipo, prioridade == null ? Prioridade.MEDIA : prioridade,
				prazo, clienteId, processoId);
	}

}
