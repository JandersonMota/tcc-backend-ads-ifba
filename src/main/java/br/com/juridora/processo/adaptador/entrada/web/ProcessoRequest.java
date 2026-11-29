package br.com.juridora.processo.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.juridora.processo.aplicacao.comando.SalvarProcessoComando;
import br.com.juridora.processo.dominio.modelo.Processo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Corpo de {@code POST /api/processos} e {@code PUT /api/processos/{id}} (HU14). A edição
 * substitui os dados inteiros. Não tem {@code tenantId}: o processo é do escritório do token. Não
 * tem tribunal: ele sai do número CNJ, que o domínio valida (formato, dígito e tribunal, RN11).
 */
record ProcessoRequest(
		@Schema(description = "Número CNJ, com ou sem pontuação", example = "0001234-91.2026.8.05.0001")
		@NotBlank(message = "O número CNJ é obrigatório.")
		@Size(max = 25, message = "O número CNJ deve ter até {max} caracteres.")
		String numeroCnj,

		@Schema(example = "Salvador")
		@Size(max = Processo.TAMANHO_COMARCA, message = "A comarca deve ter até {max} caracteres.")
		String comarca,

		@Schema(description = "Vara ou órgão julgador", example = "1ª Vara Cível")
		@Size(max = Processo.TAMANHO_VARA, message = "A vara deve ter até {max} caracteres.")
		String vara,

		@Schema(example = "Procedimento Comum Cível")
		@Size(max = Processo.TAMANHO_CLASSE, message = "A classe deve ter até {max} caracteres.")
		String classe,

		@Schema(example = "Indenização por Dano Moral")
		@Size(max = Processo.TAMANHO_ASSUNTO, message = "O assunto deve ter até {max} caracteres.")
		String assunto,

		@Schema(description = "Em reais, com até 2 casas decimais", example = "15000.00")
		@PositiveOrZero(message = "O valor da causa não pode ser negativo.")
		@Digits(integer = 13, fraction = 2, message = "O valor da causa deve ter até 13 dígitos e 2 casas decimais.")
		BigDecimal valorCausa,

		@Schema(description = "Não pode estar no futuro nem antes do ano do número", example = "2026-03-10")
		LocalDate dataDistribuicao) {

	SalvarProcessoComando paraComando() {
		return new SalvarProcessoComando(numeroCnj, comarca, vara, classe, assunto, valorCausa, dataDistribuicao);
	}

}
