package br.com.juridora.financeiro;

import java.math.BigDecimal;

/**
 * O que falta receber ou pagar nas contas abertas do escritório (dashboard, HU26). Os valores são
 * saldos: o valor das contas menos o que já foi pago (HU24).
 *
 * @param contas    contas abertas, inclusive as atrasadas
 * @param emAberto  saldo dessas contas
 * @param atrasadas contas com o vencimento antes de hoje (RN18)
 * @param atrasado  saldo das atrasadas
 */
public record PendenciasDeContas(long contas, BigDecimal emAberto, long atrasadas, BigDecimal atrasado) {
}
