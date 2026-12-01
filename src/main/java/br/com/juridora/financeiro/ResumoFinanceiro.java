package br.com.juridora.financeiro;

import java.math.BigDecimal;

/**
 * Indicadores financeiros do escritório (dashboard, HU26).
 *
 * @param receitas receitas com data no período (avulsas e geradas por recebimento)
 * @param despesas despesas com data no período (avulsas e geradas por pagamento)
 * @param aReceber saldos das contas a receber abertas, sem período
 * @param aPagar   saldos das contas a pagar abertas, sem período
 */
public record ResumoFinanceiro(BigDecimal receitas, BigDecimal despesas, PendenciasDeContas aReceber,
		PendenciasDeContas aPagar) {

	/** Receitas menos despesas do período; pode ser negativo. */
	public BigDecimal saldo() {
		return receitas.subtract(despesas);
	}

}
