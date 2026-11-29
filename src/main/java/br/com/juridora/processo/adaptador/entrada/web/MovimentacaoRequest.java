package br.com.juridora.processo.adaptador.entrada.web;

import java.time.LocalDate;

import br.com.juridora.processo.aplicacao.comando.SalvarMovimentacaoComando;
import br.com.juridora.processo.dominio.modelo.Movimentacao;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corpo de {@code POST /api/processos/{id}/movimentacoes} e {@code PUT .../movimentacoes/{movimentacaoId}}
 * (HU16). A edição substitui a data e a descrição; a origem é sempre manual (RN14).
 */
record MovimentacaoRequest(
		@Schema(description = "Data do andamento; não pode estar no futuro", example = "2026-08-20")
		@NotNull(message = "A data da movimentação é obrigatória.")
		LocalDate data,

		@Schema(example = "Sentença publicada")
		@NotBlank(message = "A descrição da movimentação é obrigatória.")
		@Size(max = Movimentacao.TAMANHO_DESCRICAO, message = "A descrição da movimentação deve ter até {max} caracteres.")
		String descricao) {

	SalvarMovimentacaoComando paraComando() {
		return new SalvarMovimentacaoComando(data, descricao);
	}

}
