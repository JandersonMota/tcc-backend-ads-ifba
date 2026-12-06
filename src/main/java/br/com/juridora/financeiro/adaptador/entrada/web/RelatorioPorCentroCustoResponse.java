package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.consulta.RelatorioPorCentroCusto;
import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

/** Receitas, despesas e resultado por centro de custo (HU32). */
record RelatorioPorCentroCustoResponse(LocalDate dataDe, LocalDate dataAte, List<Item> itens, BigDecimal receitas,
		BigDecimal despesas, BigDecimal saldo) {

	/** Nome próprio no OpenAPI: o relatório por categoria também tem um {@code Item}. */
	@Schema(name = "ItemPorCentroCusto")
	record Item(@Nullable UUID centroCustoId, @Nullable String nome, BigDecimal receitas, BigDecimal despesas,
			BigDecimal saldo) {
	}

	static RelatorioPorCentroCustoResponse de(RelatorioPorCentroCusto relatorio) {
		return new RelatorioPorCentroCustoResponse(relatorio.dataDe(), relatorio.dataAte(), relatorio.itens().stream()
				.map(item -> new Item(item.centroCustoId(), item.nome(), item.receitas().valor(),
						item.despesas().valor(), item.saldo().valor()))
				.toList(), relatorio.receitas().valor(), relatorio.despesas().valor(), relatorio.saldo().valor());
	}

}
