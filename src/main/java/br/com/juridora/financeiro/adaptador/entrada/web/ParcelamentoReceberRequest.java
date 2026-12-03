package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.comando.ParcelarContaReceberComando;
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

/** Corpo de {@code POST /api/financeiro/contas-receber/parcelamentos} (HU31). */
record ParcelamentoReceberRequest(
		@Schema(description = "Cliente ativo do escritório")
		@NotNull(message = "O cliente da conta a receber é obrigatório.")
		UUID clienteId,

		@Schema(description = "Honorário do mesmo cliente; opcional. As contas dele, com o total, não passam do valor do honorário")
		UUID honorarioId,

		@Schema(description = "Cada parcela recebe o número no fim, ex.: \"Honorários (1/3)\"", example = "Honorários")
		@NotBlank(message = "A descrição do parcelamento é obrigatória.")
		@Size(max = Parcelamento.TAMANHO_DESCRICAO, message = "A descrição do parcelamento deve ter até {max} caracteres.")
		String descricao,

		@Schema(description = "Valor total em reais, até duas casas decimais; a diferença de centavos fica na primeira parcela",
				example = "1000.00")
		@NotNull(message = "O valor total do parcelamento é obrigatório.")
		@Positive(message = "O valor total do parcelamento deve ser maior que zero.")
		@Digits(integer = Dinheiro.DIGITOS_INTEIROS, fraction = Dinheiro.CASAS_DECIMAIS,
				message = "O valor total deve ter até {integer} dígitos inteiros e {fraction} casas decimais.")
		BigDecimal valorTotal,

		@Schema(description = "Quantidade de parcelas", example = "3")
		@NotNull(message = "A quantidade de parcelas é obrigatória.")
		@Min(value = Parcelamento.MINIMO_DE_PARCELAS, message = "O parcelamento deve ter ao menos {value} parcelas.")
		@Max(value = Parcelamento.MAXIMO_DE_PARCELAS, message = "O parcelamento deve ter até {value} parcelas.")
		Integer parcelas,

		@Schema(description = "Vencimento da primeira parcela; as demais vencem no mesmo dia dos meses seguintes",
				example = "2027-01-10")
		@NotNull(message = "O primeiro vencimento do parcelamento é obrigatório.")
		LocalDate primeiroVencimento,

		@Schema(description = "Categoria de receita de todas as parcelas; opcional")
		UUID categoriaId,

		@Schema(description = "Centro de custo de todas as parcelas; opcional")
		UUID centroCustoId) {

	ParcelarContaReceberComando paraComando() {
		return new ParcelarContaReceberComando(clienteId, honorarioId, descricao, valorTotal, parcelas,
				primeiroVencimento, categoriaId, centroCustoId);
	}

}
