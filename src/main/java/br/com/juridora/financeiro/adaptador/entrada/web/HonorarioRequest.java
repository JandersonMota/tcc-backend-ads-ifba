package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.comando.SalvarHonorarioComando;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.Honorario;
import br.com.juridora.financeiro.dominio.modelo.TipoHonorario;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Corpo de {@code POST /api/financeiro/honorarios} e {@code PUT /api/financeiro/honorarios/{id}}
 * (HU22). A edição substitui os dados inteiros.
 */
record HonorarioRequest(
		@Schema(description = "Cliente ativo do escritório")
		@NotNull(message = "O cliente do honorário é obrigatório.")
		UUID clienteId,

		@Schema(description = "Processo não desativado do escritório, que tenha o cliente")
		@NotNull(message = "O processo do honorário é obrigatório.")
		UUID processoId,

		@Schema(description = "FIXO, PARCELADO ou POR_ETAPA", example = "PARCELADO")
		@NotNull(message = "O tipo do honorário é obrigatório (FIXO, PARCELADO ou POR_ETAPA).")
		TipoHonorario tipo,

		@Schema(description = "Valor total em reais, até duas casas decimais", example = "4500.00")
		@NotNull(message = "O valor do honorário é obrigatório.")
		@Positive(message = "O valor do honorário deve ser maior que zero.")
		@Digits(integer = Dinheiro.DIGITOS_INTEIROS, fraction = Dinheiro.CASAS_DECIMAIS,
				message = "O valor do honorário deve ter até {integer} dígitos inteiros e {fraction} casas decimais.")
		BigDecimal valor,

		@Schema(example = "Ação trabalhista: 3 parcelas mensais")
		@NotBlank(message = "A descrição do honorário é obrigatória.")
		@Size(max = Honorario.TAMANHO_DESCRICAO, message = "A descrição do honorário deve ter até {max} caracteres.")
		String descricao,

		@Schema(description = "Contrato vigente do mesmo cliente (e do mesmo processo, se o contrato tiver um), "
				+ "opcional (HU31). Os honorários do contrato somam até o valor dele.")
		UUID contratoId) {

	SalvarHonorarioComando paraComando() {
		return new SalvarHonorarioComando(clienteId, processoId, tipo, valor, descricao, contratoId);
	}

}
