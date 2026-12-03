package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.comando.SalvarContratoComando;
import br.com.juridora.financeiro.dominio.modelo.Contrato;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Corpo de {@code POST /api/financeiro/contratos} e {@code PUT /api/financeiro/contratos/{id}}
 * (HU31). A edição substitui os dados inteiros; o status muda pelas ações.
 */
record ContratoRequest(
		@Schema(description = "Cliente ativo do escritório")
		@NotNull(message = "O cliente do contrato é obrigatório.")
		UUID clienteId,

		@Schema(description = "Processo não desativado do escritório, que tenha o cliente; opcional")
		UUID processoId,

		@Schema(example = "Prestação de serviços advocatícios na ação trabalhista")
		@NotBlank(message = "O objeto do contrato é obrigatório.")
		@Size(max = Contrato.TAMANHO_OBJETO, message = "O objeto do contrato deve ter até {max} caracteres.")
		String objeto,

		@Schema(description = "Valor combinado em reais, até duas casas decimais", example = "12000.00")
		@NotNull(message = "O valor do contrato é obrigatório.")
		@Positive(message = "O valor do contrato deve ser maior que zero.")
		@Digits(integer = Dinheiro.DIGITOS_INTEIROS, fraction = Dinheiro.CASAS_DECIMAIS,
				message = "O valor do contrato deve ter até {integer} dígitos inteiros e {fraction} casas decimais.")
		BigDecimal valor,

		@Schema(description = "Início da vigência", example = "2026-12-01")
		@NotNull(message = "O início da vigência do contrato é obrigatório.")
		LocalDate inicio,

		@Schema(description = "Fim da vigência, opcional; não antes do início", example = "2027-11-30")
		LocalDate fim) {

	SalvarContratoComando paraComando() {
		return new SalvarContratoComando(clienteId, processoId, objeto, valor, inicio, fim);
	}

}
