package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.comando.SalvarLancamentoComando;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Corpo de {@code POST} e {@code PUT} em {@code /api/financeiro/receitas} e {@code /despesas}
 * (HU25). A edição substitui os dados inteiros.
 */
record LancamentoRequest(
		@Schema(example = "Venda de material de escritório usado")
		@NotBlank(message = "A descrição do lançamento é obrigatória.")
		@Size(max = Conta.TAMANHO_DESCRICAO, message = "A descrição do lançamento deve ter até {max} caracteres.")
		String descricao,

		@Schema(description = "Valor em reais, até duas casas decimais", example = "350.00")
		@NotNull(message = "O valor do lançamento é obrigatório.")
		@Positive(message = "O valor do lançamento deve ser maior que zero.")
		@Digits(integer = Dinheiro.DIGITOS_INTEIROS, fraction = Dinheiro.CASAS_DECIMAIS,
				message = "O valor do lançamento deve ter até {integer} dígitos inteiros e {fraction} casas decimais.")
		BigDecimal valor,

		@Schema(description = "Dia em que entrou ou saiu do caixa; não pode ser futuro", example = "2026-12-01")
		@NotNull(message = "A data do lançamento é obrigatória.")
		LocalDate data,

		@Schema(description = "Categoria de receita nas receitas e de despesa nas despesas (HU31); opcional")
		UUID categoriaId,

		@Schema(description = "Centro de custo (HU31); opcional")
		UUID centroCustoId) {

	SalvarLancamentoComando paraComando() {
		return new SalvarLancamentoComando(descricao, valor, data, categoriaId, centroCustoId);
	}

}
