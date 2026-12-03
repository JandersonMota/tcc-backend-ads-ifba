package br.com.juridora.financeiro.aplicacao.consulta;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import br.com.juridora.financeiro.dominio.modelo.Dinheiro;

/**
 * Fluxo de caixa do período (HU32, RF34): o realizado (receitas e despesas, avulsas e geradas por
 * pagamento, RN19) e o previsto (o que falta receber e pagar das contas abertas, pelo vencimento),
 * linha a linha, com o saldo acumulado e o projetado.
 * <p>
 * O saldo acumulado parte do {@code saldoAnterior} (receitas menos despesas de antes do período). O
 * projetado soma a ele, além do realizado, o previsto até o fim da linha, a começar pelo que ficou em
 * aberto de antes do período: é o caixa se tudo o que vence até ali for recebido e pago.
 *
 * @param saldoAnterior    receitas menos despesas com data antes de {@code dataDe}
 * @param aReceberAnterior o que falta receber das contas abertas que venceram antes de {@code dataDe}
 * @param aPagarAnterior   o que falta pagar das contas abertas que venceram antes de {@code dataDe}
 * @param linhas           uma por dia ou mês do período, em ordem, inclusive as sem movimento
 */
public record FluxoDeCaixa(LocalDate dataDe, LocalDate dataAte, AgrupamentoDoFluxo agrupamento, Dinheiro saldoAnterior,
		Dinheiro aReceberAnterior, Dinheiro aPagarAnterior, List<Linha> linhas, Totais totais) {

	/**
	 * @param saldo          receitas menos despesas da linha
	 * @param saldoAcumulado saldo anterior mais os saldos até esta linha
	 * @param aReceber       o que falta receber das contas abertas que vencem na linha
	 * @param aPagar         o que falta pagar das contas abertas que vencem na linha
	 * @param saldoProjetado saldo acumulado mais o previsto até esta linha (com o de antes do período)
	 */
	public record Linha(LocalDate inicio, LocalDate fim, Dinheiro receitas, Dinheiro despesas, Dinheiro saldo,
			Dinheiro saldoAcumulado, Dinheiro aReceber, Dinheiro aPagar, Dinheiro saldoProjetado) {
	}

	/**
	 * @param saldoFinal          saldo acumulado no fim do período
	 * @param saldoProjetadoFinal saldo projetado no fim do período
	 */
	public record Totais(Dinheiro receitas, Dinheiro despesas, Dinheiro saldo, Dinheiro saldoFinal, Dinheiro aReceber,
			Dinheiro aPagar, Dinheiro saldoProjetadoFinal) {
	}

	/**
	 * Monta as linhas a partir das somas por dia.
	 *
	 * @param receitas e os demais mapas: soma por dia, só nos dias com movimento
	 */
	static FluxoDeCaixa montar(LocalDate de, LocalDate ate, AgrupamentoDoFluxo agrupamento, Dinheiro saldoAnterior,
			Dinheiro aReceberAnterior, Dinheiro aPagarAnterior, Map<LocalDate, Dinheiro> receitas,
			Map<LocalDate, Dinheiro> despesas, Map<LocalDate, Dinheiro> aReceber, Map<LocalDate, Dinheiro> aPagar) {
		List<Linha> linhas = new ArrayList<>();
		Dinheiro acumulado = saldoAnterior;
		Dinheiro previstoAcumulado = aReceberAnterior.subtrair(aPagarAnterior);
		Dinheiro totalReceitas = Dinheiro.ZERO;
		Dinheiro totalDespesas = Dinheiro.ZERO;
		Dinheiro totalAReceber = Dinheiro.ZERO;
		Dinheiro totalAPagar = Dinheiro.ZERO;
		for (LocalDate inicio = de; !inicio.isAfter(ate); ) {
			LocalDate fim = agrupamento.fimDaLinha(inicio, ate);
			Dinheiro receitasDaLinha = somar(receitas, inicio, fim);
			Dinheiro despesasDaLinha = somar(despesas, inicio, fim);
			Dinheiro aReceberDaLinha = somar(aReceber, inicio, fim);
			Dinheiro aPagarDaLinha = somar(aPagar, inicio, fim);
			Dinheiro saldo = receitasDaLinha.subtrair(despesasDaLinha);
			acumulado = acumulado.somar(saldo);
			previstoAcumulado = previstoAcumulado.somar(aReceberDaLinha).subtrair(aPagarDaLinha);
			linhas.add(new Linha(inicio, fim, receitasDaLinha, despesasDaLinha, saldo, acumulado, aReceberDaLinha,
					aPagarDaLinha, acumulado.somar(previstoAcumulado)));
			totalReceitas = totalReceitas.somar(receitasDaLinha);
			totalDespesas = totalDespesas.somar(despesasDaLinha);
			totalAReceber = totalAReceber.somar(aReceberDaLinha);
			totalAPagar = totalAPagar.somar(aPagarDaLinha);
			inicio = fim.plusDays(1);
		}
		Totais totais = new Totais(totalReceitas, totalDespesas, totalReceitas.subtrair(totalDespesas), acumulado,
				totalAReceber, totalAPagar, acumulado.somar(previstoAcumulado));
		return new FluxoDeCaixa(de, ate, agrupamento, saldoAnterior, aReceberAnterior, aPagarAnterior,
				List.copyOf(linhas), totais);
	}

	private static Dinheiro somar(Map<LocalDate, Dinheiro> porDia, LocalDate inicio, LocalDate fim) {
		Dinheiro soma = Dinheiro.ZERO;
		for (LocalDate dia = inicio; !dia.isAfter(fim); dia = dia.plusDays(1)) {
			Dinheiro valor = porDia.get(dia);
			if (valor != null) {
				soma = soma.somar(valor);
			}
		}
		return soma;
	}

}
