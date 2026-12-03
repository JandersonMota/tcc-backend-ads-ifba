package br.com.juridora.financeiro.aplicacao.consulta;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

/**
 * Como o fluxo de caixa divide o período (HU32): uma linha por dia ou por mês. Cada agrupamento tem
 * um limite de linhas, para a resposta não crescer sem controle.
 */
public enum AgrupamentoDoFluxo {

	/** Uma linha por dia; até 366 (um ano). */
	DIA(366),

	/** Uma linha por mês (o primeiro e o último podem ser parciais); até 60 (cinco anos). */
	MES(60);

	private final int limite;

	AgrupamentoDoFluxo(int limite) {
		this.limite = limite;
	}

	public int limite() {
		return limite;
	}

	/** Quantas linhas o período {@code [de, ate]} gera. */
	long linhas(LocalDate de, LocalDate ate) {
		return switch (this) {
			case DIA -> ChronoUnit.DAYS.between(de, ate) + 1;
			case MES -> ChronoUnit.MONTHS.between(YearMonth.from(de), YearMonth.from(ate)) + 1;
		};
	}

	/** O último dia da linha que começa em {@code inicio}, sem passar do fim do período. */
	LocalDate fimDaLinha(LocalDate inicio, LocalDate ate) {
		LocalDate fim = this == DIA ? inicio : YearMonth.from(inicio).atEndOfMonth();
		return fim.isAfter(ate) ? ate : fim;
	}

}
