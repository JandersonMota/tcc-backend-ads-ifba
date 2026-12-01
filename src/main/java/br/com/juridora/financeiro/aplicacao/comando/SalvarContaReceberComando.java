package br.com.juridora.financeiro.aplicacao.comando;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Dados de uma conta a receber para registrar ou substituir (HU23); o domínio valida. O honorário é
 * opcional ({@code null} para cobrança avulsa).
 */
public record SalvarContaReceberComando(UUID clienteId, UUID honorarioId, String descricao, BigDecimal valor,
		LocalDate vencimento) {
}
