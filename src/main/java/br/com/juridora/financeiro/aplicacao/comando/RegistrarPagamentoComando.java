package br.com.juridora.financeiro.aplicacao.comando;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.juridora.financeiro.dominio.modelo.FormaPagamento;

/** Dados de um pagamento de conta (HU24); o domínio valida. */
public record RegistrarPagamentoComando(LocalDate data, BigDecimal valor, FormaPagamento forma) {
}
