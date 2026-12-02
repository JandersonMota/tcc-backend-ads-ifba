package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.comando.SalvarContaPagarComando;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Corpo de {@code POST /api/financeiro/contas-pagar} e {@code PUT /api/financeiro/contas-pagar/{id}}
 * (HU23). A edição substitui os dados inteiros.
 */
record ContaPagarRequest(
		@Schema(example = "Imobiliária Centro")
		@NotBlank(message = "O fornecedor da conta a pagar é obrigatório.")
		@Size(max = ContaPagar.TAMANHO_FORNECEDOR, message = "O fornecedor deve ter até {max} caracteres.")
		String fornecedor,

		@Schema(example = "Aluguel de dezembro")
		@NotBlank(message = "A descrição da conta é obrigatória.")
		@Size(max = Conta.TAMANHO_DESCRICAO, message = "A descrição da conta deve ter até {max} caracteres.")
		String descricao,

		@Schema(description = "Valor em reais, até duas casas decimais", example = "2300.00")
		@NotNull(message = "O valor da conta é obrigatório.")
		@Positive(message = "O valor da conta deve ser maior que zero.")
		@Digits(integer = Dinheiro.DIGITOS_INTEIROS, fraction = Dinheiro.CASAS_DECIMAIS,
				message = "O valor da conta deve ter até {integer} dígitos inteiros e {fraction} casas decimais.")
		BigDecimal valor,

		@Schema(example = "2026-12-05")
		@NotNull(message = "O vencimento da conta é obrigatório.")
		LocalDate vencimento,

		@Schema(description = "Categoria de despesa (HU31); opcional")
		UUID categoriaId,

		@Schema(description = "Centro de custo (HU31); opcional")
		UUID centroCustoId) {

	SalvarContaPagarComando paraComando() {
		return new SalvarContaPagarComando(fornecedor, descricao, valor, vencimento, categoriaId, centroCustoId);
	}

}
