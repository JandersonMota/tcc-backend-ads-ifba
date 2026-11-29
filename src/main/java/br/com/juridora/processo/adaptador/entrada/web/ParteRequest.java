package br.com.juridora.processo.adaptador.entrada.web;

import br.com.juridora.processo.aplicacao.comando.SalvarParteComando;
import br.com.juridora.processo.dominio.modelo.Parte;
import br.com.juridora.processo.dominio.modelo.Polo;
import br.com.juridora.processo.dominio.modelo.TipoPessoa;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corpo de {@code POST /api/processos/{id}/partes} e {@code PUT .../partes/{parteId}} (HU15). A
 * edição substitui os dados inteiros. O documento é opcional e, quando vem, é validado (RN10).
 */
record ParteRequest(
		@Schema(example = "Banco Exemplo S.A.")
		@NotBlank(message = "O nome da parte é obrigatório.")
		@Size(max = Parte.TAMANHO_NOME, message = "O nome da parte deve ter até {max} caracteres.")
		String nome,

		@Schema(description = "PF (CPF) ou PJ (CNPJ)", example = "PJ")
		@NotNull(message = "O tipo de pessoa da parte é obrigatório (PF ou PJ).")
		TipoPessoa tipoPessoa,

		@Schema(description = "CPF ou CNPJ, com ou sem pontuação; opcional", example = "12.ABC.345/01DE-35")
		@Size(max = 20, message = "O documento deve ter até {max} caracteres.")
		String documento,

		@Schema(description = "ATIVO (autor), PASSIVO (réu) ou TERCEIRO", example = "PASSIVO")
		@NotNull(message = "O polo da parte é obrigatório (ATIVO, PASSIVO ou TERCEIRO).")
		Polo polo) {

	SalvarParteComando paraComando() {
		return new SalvarParteComando(nome, tipoPessoa, documento, polo);
	}

}
