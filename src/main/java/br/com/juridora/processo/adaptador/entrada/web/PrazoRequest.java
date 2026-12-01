package br.com.juridora.processo.adaptador.entrada.web;

import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.processo.aplicacao.comando.SalvarPrazoComando;
import br.com.juridora.processo.dominio.modelo.Prazo;
import br.com.juridora.processo.dominio.modelo.PrioridadePrazo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corpo de {@code POST /api/processos/{id}/prazos} e {@code PUT .../prazos/{prazoId}} (HU27). A
 * edição substitui os dados inteiros; o status muda pelas rotas de ação.
 */
record PrazoRequest(
		@Schema(example = "Apresentar contestação")
		@NotBlank(message = "A descrição do prazo é obrigatória.")
		@Size(max = Prazo.TAMANHO_DESCRICAO, message = "A descrição do prazo deve ter até {max} caracteres.")
		String descricao,

		@Schema(description = "Usuário ativo do escritório; sem informar, quem agenda (na edição, mantém o atual)")
		UUID responsavelId,

		@Schema(description = "Intimação ou publicação; opcional, até a data final", example = "2026-12-01")
		LocalDate dataInicio,

		@Schema(description = "Último dia do prazo", example = "2026-12-16")
		@NotNull(message = "A data final do prazo é obrigatória.")
		LocalDate dataFim,

		@Schema(description = "BAIXA, MEDIA ou ALTA; sem informar, MEDIA", example = "ALTA")
		PrioridadePrazo prioridade) {

	SalvarPrazoComando paraComando() {
		return new SalvarPrazoComando(descricao, responsavelId, dataInicio, dataFim, prioridade);
	}

}
