package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.juridora.financeiro.aplicacao.comando.RegistrarPagamentoComando;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.FormaPagamento;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Corpo de {@code POST /api/financeiro/contas-receber|contas-pagar/{id}/pagamentos} (HU24). */
record PagamentoRequest(
		@Schema(description = "Dia do pagamento; não pode ser futuro", example = "2026-12-01")
		@NotNull(message = "A data do pagamento é obrigatória.")
		LocalDate data,

		@Schema(description = "Valor pago, até o saldo da conta e com até duas casas decimais", example = "500.00")
		@NotNull(message = "O valor do pagamento é obrigatório.")
		@Positive(message = "O valor do pagamento deve ser maior que zero.")
		@Digits(integer = Dinheiro.DIGITOS_INTEIROS, fraction = Dinheiro.CASAS_DECIMAIS,
				message = "O valor do pagamento deve ter até {integer} dígitos inteiros e {fraction} casas decimais.")
		BigDecimal valor,

		@Schema(description = "PIX, BOLETO, CARTAO, DINHEIRO ou TRANSFERENCIA", example = "PIX")
		@NotNull(message = "A forma do pagamento é obrigatória.")
		FormaPagamento forma) {

	RegistrarPagamentoComando paraComando() {
		return new RegistrarPagamentoComando(data, valor, forma);
	}

}
