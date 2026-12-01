package br.com.juridora.financeiro.dominio.modelo;

/**
 * O que falta receber ou pagar nas contas abertas (não pagas nem canceladas) do escritório
 * (dashboard, HU26). Os valores são saldos: o valor da conta menos o que já foi pago (HU24).
 *
 * @param contas    contas abertas, inclusive as atrasadas
 * @param emAberto  saldo dessas contas
 * @param atrasadas contas abertas com o vencimento antes de hoje (RN18)
 * @param atrasado  saldo das atrasadas
 */
public record TotaisEmAberto(long contas, Dinheiro emAberto, long atrasadas, Dinheiro atrasado) {

	public static final TotaisEmAberto NENHUM = new TotaisEmAberto(0, Dinheiro.ZERO, 0, Dinheiro.ZERO);

}
