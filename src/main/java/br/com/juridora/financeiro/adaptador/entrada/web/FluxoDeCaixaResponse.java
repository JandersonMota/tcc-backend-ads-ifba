package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import br.com.juridora.financeiro.aplicacao.consulta.AgrupamentoDoFluxo;
import br.com.juridora.financeiro.aplicacao.consulta.FluxoDeCaixa;

/** Fluxo de caixa (HU32): realizado, previsto e saldos, linha a linha. */
record FluxoDeCaixaResponse(LocalDate dataDe, LocalDate dataAte, AgrupamentoDoFluxo agrupamento,
		BigDecimal saldoAnterior, BigDecimal aReceberAnterior, BigDecimal aPagarAnterior, List<Linha> linhas,
		Totais totais) {

	record Linha(LocalDate inicio, LocalDate fim, BigDecimal receitas, BigDecimal despesas, BigDecimal saldo,
			BigDecimal saldoAcumulado, BigDecimal aReceber, BigDecimal aPagar, BigDecimal saldoProjetado) {
	}

	record Totais(BigDecimal receitas, BigDecimal despesas, BigDecimal saldo, BigDecimal saldoFinal,
			BigDecimal aReceber, BigDecimal aPagar, BigDecimal saldoProjetadoFinal) {
	}

	static FluxoDeCaixaResponse de(FluxoDeCaixa fluxo) {
		FluxoDeCaixa.Totais totais = fluxo.totais();
		return new FluxoDeCaixaResponse(fluxo.dataDe(), fluxo.dataAte(), fluxo.agrupamento(),
				fluxo.saldoAnterior().valor(), fluxo.aReceberAnterior().valor(), fluxo.aPagarAnterior().valor(),
				fluxo.linhas().stream()
						.map(linha -> new Linha(linha.inicio(), linha.fim(), linha.receitas().valor(),
								linha.despesas().valor(), linha.saldo().valor(), linha.saldoAcumulado().valor(),
								linha.aReceber().valor(), linha.aPagar().valor(), linha.saldoProjetado().valor()))
						.toList(),
				new Totais(totais.receitas().valor(), totais.despesas().valor(), totais.saldo().valor(),
						totais.saldoFinal().valor(), totais.aReceber().valor(), totais.aPagar().valor(),
						totais.saldoProjetadoFinal().valor()));
	}

}
