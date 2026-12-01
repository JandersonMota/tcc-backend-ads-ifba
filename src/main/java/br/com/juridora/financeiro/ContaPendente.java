package br.com.juridora.financeiro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Conta aberta vencida ou vencendo (dashboard, HU26).
 *
 * @param tipo       a receber ou a pagar
 * @param clienteId  o cliente da conta a receber; {@code null} na conta a pagar
 * @param fornecedor o fornecedor da conta a pagar; {@code null} na conta a receber
 * @param saldo      o que falta pagar
 * @param atrasada   vencimento antes de hoje (RN18)
 */
public record ContaPendente(UUID id, TipoConta tipo, String descricao, UUID clienteId, String fornecedor,
		BigDecimal saldo, LocalDate vencimento, boolean atrasada) {
}
