package br.com.juridora.financeiro.aplicacao.comando;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Dados de uma receita ou despesa avulsa para registrar ou substituir (HU25); o domínio valida. */
public record SalvarLancamentoComando(String descricao, BigDecimal valor, LocalDate data) {
}
