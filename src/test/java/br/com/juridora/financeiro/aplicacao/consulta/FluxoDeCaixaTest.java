package br.com.juridora.financeiro.aplicacao.consulta;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import org.junit.jupiter.api.Test;

/** HU32: montagem do fluxo de caixa e dos relatórios por classificação. */
class FluxoDeCaixaTest {

	private static final LocalDate DE = LocalDate.of(2026, 1, 15);

	private static final LocalDate ATE = LocalDate.of(2026, 3, 10);

	@Test
	void porMesComOPrimeiroEOUltimoParciaisEOsSaldos() {
		FluxoDeCaixa fluxo = FluxoDeCaixa.montar(DE, ATE, AgrupamentoDoFluxo.MES, d("100"), d("30"), d("10"),
				Map.of(LocalDate.of(2026, 1, 15), d("500"), LocalDate.of(2026, 1, 31), d("50"),
						LocalDate.of(2026, 3, 10), d("200")),
				Map.of(LocalDate.of(2026, 2, 1), d("300")),
				Map.of(LocalDate.of(2026, 2, 20), d("1000")),
				Map.of(LocalDate.of(2026, 3, 5), d("400")));

		List<FluxoDeCaixa.Linha> linhas = fluxo.linhas();
		assertThat(linhas).extracting(FluxoDeCaixa.Linha::inicio, FluxoDeCaixa.Linha::fim).containsExactly(
				org.assertj.core.groups.Tuple.tuple(DE, LocalDate.of(2026, 1, 31)),
				org.assertj.core.groups.Tuple.tuple(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)),
				org.assertj.core.groups.Tuple.tuple(LocalDate.of(2026, 3, 1), ATE));
		// Janeiro: 550 de receita; acumulado 100 + 550; projetado soma o previsto de antes (30 - 10).
		assertThat(linhas.get(0).receitas()).isEqualTo(d("550"));
		assertThat(linhas.get(0).saldoAcumulado()).isEqualTo(d("650"));
		assertThat(linhas.get(0).saldoProjetado()).isEqualTo(d("670"));
		// Fevereiro: -300 realizado, +1000 a receber.
		assertThat(linhas.get(1).saldo()).isEqualTo(d("-300"));
		assertThat(linhas.get(1).saldoAcumulado()).isEqualTo(d("350"));
		assertThat(linhas.get(1).aReceber()).isEqualTo(d("1000"));
		assertThat(linhas.get(1).saldoProjetado()).isEqualTo(d("1370"));
		// Março: +200 realizado, -400 a pagar.
		assertThat(linhas.get(2).saldoAcumulado()).isEqualTo(d("550"));
		assertThat(linhas.get(2).saldoProjetado()).isEqualTo(d("1170"));

		FluxoDeCaixa.Totais totais = fluxo.totais();
		assertThat(totais.receitas()).isEqualTo(d("750"));
		assertThat(totais.despesas()).isEqualTo(d("300"));
		assertThat(totais.saldo()).isEqualTo(d("450"));
		assertThat(totais.saldoFinal()).isEqualTo(d("550"));
		assertThat(totais.aReceber()).isEqualTo(d("1000"));
		assertThat(totais.aPagar()).isEqualTo(d("400"));
		assertThat(totais.saldoProjetadoFinal()).isEqualTo(d("1170"));
	}

	@Test
	void porDiaTrazTodosOsDiasInclusiveOsSemMovimento() {
		LocalDate de = LocalDate.of(2026, 2, 27);
		FluxoDeCaixa fluxo = FluxoDeCaixa.montar(de, LocalDate.of(2026, 3, 2), AgrupamentoDoFluxo.DIA, Dinheiro.ZERO,
				Dinheiro.ZERO, Dinheiro.ZERO, Map.of(LocalDate.of(2026, 3, 1), d("10")), Map.of(), Map.of(), Map.of());

		assertThat(fluxo.linhas()).hasSize(4).allMatch(linha -> linha.inicio().equals(linha.fim()));
		assertThat(fluxo.linhas()).extracting(FluxoDeCaixa.Linha::saldoAcumulado)
				.containsExactly(d("0"), d("0"), d("10"), d("10"));
	}

	@Test
	void limiteDeLinhas() {
		assertThat(AgrupamentoDoFluxo.DIA.linhas(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31))).isEqualTo(366);
		assertThat(AgrupamentoDoFluxo.MES.linhas(LocalDate.of(2022, 1, 31), LocalDate.of(2026, 12, 1))).isEqualTo(60);
		assertThat(AgrupamentoDoFluxo.MES.linhas(DE, DE)).isEqualTo(1);
	}

	@Test
	void porCategoriaComPercentuaisESemCategoriaPorUltimo() {
		UUID honorarios = UUID.randomUUID();
		UUID consultas = UUID.randomUUID();
		Map<UUID, Dinheiro> somas = new HashMap<>();
		somas.put(null, d("500"));
		somas.put(consultas, d("250"));
		somas.put(honorarios, d("250"));

		RelatorioPorCategoria.Grupo grupo = RelatorioPorCategoria.grupo(somas,
				Map.of(honorarios, "Honorários", consultas, "Consultas"));

		assertThat(grupo.total()).isEqualTo(d("1000"));
		assertThat(grupo.itens()).extracting(RelatorioPorCategoria.Item::nome)
				.containsExactly("Consultas", "Honorários", null);
		assertThat(grupo.itens()).extracting(RelatorioPorCategoria.Item::percentual)
				.containsExactly(new BigDecimal("25.00"), new BigDecimal("25.00"), new BigDecimal("50.00"));
		assertThat(RelatorioPorCategoria.percentual(d("1"), d("3"))).isEqualByComparingTo("33.33");
		assertThat(RelatorioPorCategoria.grupo(Map.of(), Map.of()).itens()).isEmpty();
	}

	@Test
	void porCentroCustoJuntaReceitasEDespesas() {
		UUID trabalhista = UUID.randomUUID();
		UUID civel = UUID.randomUUID();
		Map<UUID, Dinheiro> receitas = new HashMap<>();
		receitas.put(trabalhista, d("900"));
		receitas.put(null, d("100"));
		Map<UUID, Dinheiro> despesas = Map.of(civel, d("300"), trabalhista, d("200"));

		RelatorioPorCentroCusto relatorio = RelatorioPorCentroCusto.montar(DE, ATE, receitas, despesas,
				Map.of(trabalhista, "trabalhista", civel, "Cível"));

		assertThat(relatorio.itens()).extracting(RelatorioPorCentroCusto.Item::nome)
				.containsExactly("Cível", "trabalhista", null);
		assertThat(relatorio.itens().get(0).saldo()).isEqualTo(d("-300"));
		assertThat(relatorio.itens().get(1).saldo()).isEqualTo(d("700"));
		assertThat(relatorio.receitas()).isEqualTo(d("1000"));
		assertThat(relatorio.despesas()).isEqualTo(d("500"));
		assertThat(relatorio.saldo()).isEqualTo(d("500"));
	}

	private static Dinheiro d(String valor) {
		return Dinheiro.de(valor);
	}

}
