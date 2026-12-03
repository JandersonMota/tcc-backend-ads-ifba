package br.com.juridora.financeiro.aplicacao.consulta;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Dinheiro;

/**
 * Receitas e despesas realizadas no período por categoria (HU32, RF34), com o percentual de cada uma
 * no total do seu tipo. As sem categoria vêm numa linha própria, por último.
 */
public record RelatorioPorCategoria(LocalDate dataDe, LocalDate dataAte, Grupo receitas, Grupo despesas) {

	/** @param itens do maior valor para o menor; empate pelo nome */
	public record Grupo(Dinheiro total, List<Item> itens) {
	}

	/**
	 * @param categoriaId {@code null} na linha das sem categoria
	 * @param nome        {@code null} na linha das sem categoria
	 * @param percentual  do total do grupo, com duas casas
	 */
	public record Item(UUID categoriaId, String nome, Dinheiro valor, BigDecimal percentual) {
	}

	static Grupo grupo(Map<UUID, Dinheiro> porCategoria, Map<UUID, String> nomes) {
		Dinheiro total = porCategoria.values().stream().reduce(Dinheiro.ZERO, Dinheiro::somar);
		List<Item> itens = porCategoria.entrySet().stream()
				.map(soma -> new Item(soma.getKey(), soma.getKey() == null ? null : nomes.get(soma.getKey()),
						soma.getValue(), percentual(soma.getValue(), total)))
				.sorted(Comparator.comparing((Item item) -> item.categoriaId() == null)
						.thenComparing(Item::valor, Comparator.comparing(Dinheiro::valor).reversed())
						.thenComparing(Item::nome, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
				.toList();
		return new Grupo(total, itens);
	}

	/** {@code parte} sobre {@code total} em porcentagem, com duas casas (metade para cima). */
	static BigDecimal percentual(Dinheiro parte, Dinheiro total) {
		if (!total.positivo()) {
			return BigDecimal.ZERO.setScale(2);
		}
		return parte.valor().multiply(BigDecimal.valueOf(100)).divide(total.valor(), 2, RoundingMode.HALF_UP);
	}

}
