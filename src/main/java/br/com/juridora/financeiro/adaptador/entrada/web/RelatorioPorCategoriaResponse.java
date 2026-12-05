package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.consulta.RelatorioPorCategoria;
import org.jspecify.annotations.Nullable;

/** Receitas e despesas por categoria (HU32). */
record RelatorioPorCategoriaResponse(LocalDate dataDe, LocalDate dataAte, Grupo receitas, Grupo despesas) {

	record Grupo(BigDecimal total, List<Item> itens) {
	}

	record Item(@Nullable UUID categoriaId, @Nullable String nome, BigDecimal valor, BigDecimal percentual) {
	}

	static RelatorioPorCategoriaResponse de(RelatorioPorCategoria relatorio) {
		return new RelatorioPorCategoriaResponse(relatorio.dataDe(), relatorio.dataAte(), grupo(relatorio.receitas()),
				grupo(relatorio.despesas()));
	}

	private static Grupo grupo(RelatorioPorCategoria.Grupo grupo) {
		return new Grupo(grupo.total().valor(), grupo.itens().stream()
				.map(item -> new Item(item.categoriaId(), item.nome(), item.valor().valor(), item.percentual()))
				.toList());
	}

}
