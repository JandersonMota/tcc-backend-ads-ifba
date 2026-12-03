package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.comando.ParcelarContaPagarComando;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.Parcelamento;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Corpo de {@code POST /api/financeiro/contas-pagar/parcelamentos} (HU31). */
record ParcelamentoPagarRequest(
		@Schema(example = "Papelaria Central")
		@NotBlank(message = "O fornecedor da conta a pagar é obrigatório.")
		@Size(max = ContaPagar.TAMANHO_FORNECEDOR, message = "O fornecedor deve ter até {max} caracteres.")
		String fornecedor,

		@Schema(description = "Cada parcela recebe o número no fim, ex.: \"Computadores (1/10)\"", example = "Computadores")
		@NotBlank(message = "A descrição do parcelamento é obrigatória.")
		@Size(max = Parcelamento.TAMANHO_DESCRICAO, message = "A descrição do parcelamento deve ter até {max} caracteres.")
		String descricao,

		@Schema(description = "Valor total em reais, até duas casas decimais; a diferença de centavos fica na primeira parcela",
				example = "8000.00")
		@NotNull(message = "O valor total do parcelamento é obrigatório.")
		@Positive(message = "O valor total do parcelamento deve ser maior que zero.")
		@Digits(integer = Dinheiro.DIGITOS_INTEIROS, fraction = Dinheiro.CASAS_DECIMAIS,
				message = "O valor total deve ter até {integer} dígitos inteiros e {fraction} casas decimais.")
		BigDecimal valorTotal,

		@Schema(description = "Quantidade de parcelas", example = "10")
		@NotNull(message = "A quantidade de parcelas é obrigatória.")
		@Min(value = Parcelamento.MINIMO_DE_PARCELAS, message = "O parcelamento deve ter ao menos {value} parcelas.")
		@Max(value = Parcelamento.MAXIMO_DE_PARCELAS, message = "O parcelamento deve ter até {value} parcelas.")
		Integer parcelas,

		@Schema(description = "Vencimento da primeira parcela; as demais vencem no mesmo dia dos meses seguintes",
				example = "2027-01-05")
		@NotNull(message = "O primeiro vencimento do parcelamento é obrigatório.")
		LocalDate primeiroVencimento,

		@Schema(description = "Categoria de despesa de todas as parcelas; opcional")
		UUID categoriaId,

		@Schema(description = "Centro de custo de todas as parcelas; opcional")
		UUID centroCustoId) {

	ParcelarContaPagarComando paraComando() {
		return new ParcelarContaPagarComando(fornecedor, descricao, valorTotal, parcelas, primeiroVencimento,
				categoriaId, centroCustoId);
	}

}
