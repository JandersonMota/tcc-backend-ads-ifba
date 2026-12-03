package br.com.juridora.financeiro.aplicacao.consulta;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Dinheiro;

/**
 * Receitas, despesas e resultado realizados no período por centro de custo (HU32, RF34). Os
 * lançamentos sem centro de custo vêm numa linha própria, por último.
 *
 * @param itens    por nome, sem diferenciar maiúsculas; a linha sem centro por último
 * @param receitas total das receitas do período
 * @param despesas total das despesas do período
 * @param saldo    receitas menos despesas
 */
public record RelatorioPorCentroCusto(LocalDate dataDe, LocalDate dataAte, List<Item> itens, Dinheiro receitas,
		Dinheiro despesas, Dinheiro saldo) {

	/**
	 * @param centroCustoId {@code null} na linha dos sem centro de custo
	 * @param nome          {@code null} na linha dos sem centro de custo
	 */
	public record Item(UUID centroCustoId, String nome, Dinheiro receitas, Dinheiro despesas, Dinheiro saldo) {
	}

	static RelatorioPorCentroCusto montar(LocalDate de, LocalDate ate, Map<UUID, Dinheiro> receitas,
			Map<UUID, Dinheiro> despesas, Map<UUID, String> nomes) {
		// HashMap aceita a chave nula (sem centro de custo) no get.
		Map<UUID, Dinheiro> porReceita = new HashMap<>(receitas);
		Map<UUID, Dinheiro> porDespesa = new HashMap<>(despesas);
		Set<UUID> centros = new HashSet<>(receitas.keySet());
		centros.addAll(despesas.keySet());
		List<Item> itens = centros.stream()
				.map(centro -> {
					Dinheiro receita = porReceita.getOrDefault(centro, Dinheiro.ZERO);
					Dinheiro despesa = porDespesa.getOrDefault(centro, Dinheiro.ZERO);
					return new Item(centro, centro == null ? null : nomes.get(centro), receita, despesa,
							receita.subtrair(despesa));
				})
				.sorted(Comparator.comparing((Item item) -> item.centroCustoId() == null)
						.thenComparing(Item::nome, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
						.thenComparing(item -> String.valueOf(item.centroCustoId())))
				.toList();
		Dinheiro totalReceitas = receitas.values().stream().reduce(Dinheiro.ZERO, Dinheiro::somar);
		Dinheiro totalDespesas = despesas.values().stream().reduce(Dinheiro.ZERO, Dinheiro::somar);
		return new RelatorioPorCentroCusto(de, ate, itens, totalReceitas, totalDespesas,
				totalReceitas.subtrair(totalDespesas));
	}

}
