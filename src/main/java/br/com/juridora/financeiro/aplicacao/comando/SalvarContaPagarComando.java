package br.com.juridora.financeiro.aplicacao.comando;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Dados de uma conta a pagar para registrar ou substituir (HU23); o domínio valida. */
public record SalvarContaPagarComando(String fornecedor, String descricao, BigDecimal valor, LocalDate vencimento) {
}
