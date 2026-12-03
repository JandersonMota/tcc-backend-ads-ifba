package br.com.juridora.financeiro.adaptador.entrada.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import br.com.juridora.financeiro.aplicacao.consulta.RelatorioPorCategoria;
import br.com.juridora.financeiro.aplicacao.consulta.RelatorioPorCentroCusto;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import org.junit.jupiter.api.Test;

/** HU32: CSV para planilha em português, com escape e proteção contra injeção de fórmula. */
class RelatoriosCsvTest {

	private static final LocalDate DIA = LocalDate.of(2026, 1, 1);

	@Test
	void escapaSeparadorAspasEFormulas() {
		assertThat(RelatoriosCsv.campo("Simples")).isEqualTo("Simples");
		assertThat(RelatoriosCsv.campo("Aluguel; sala")).isEqualTo("\"Aluguel; sala\"");
		assertThat(RelatoriosCsv.campo("Sala \"A\"")).isEqualTo("\"Sala \"\"A\"\"\"");
		assertThat(RelatoriosCsv.campo("=HYPERLINK(\"x\")")).isEqualTo("\"'=HYPERLINK(\"\"x\"\")\"");
		assertThat(RelatoriosCsv.campo("+55")).isEqualTo("'+55");
		assertThat(RelatoriosCsv.campo("@soma")).isEqualTo("'@soma");
		assertThat(RelatoriosCsv.campo("-1500,50")).as("número negativo").isEqualTo("-1500,50");
		assertThat(RelatoriosCsv.campo("-x")).isEqualTo("'-x");
	}

	@Test
	void porCentroCustoComBomPontoEVirgulaEVirgulaDecimal() {
		RelatorioPorCentroCusto relatorio = new RelatorioPorCentroCusto(DIA, DIA,
				List.of(new RelatorioPorCentroCusto.Item(null, null, Dinheiro.de("10.5"), Dinheiro.de("20"),
						Dinheiro.de("-9.5"))),
				Dinheiro.de("10.5"), Dinheiro.de("20"), Dinheiro.de("-9.5"));

		String csv = new String(RelatoriosCsv.porCentroCusto(relatorio), StandardCharsets.UTF_8);

		assertThat(csv).isEqualTo("﻿Centro de custo;Receitas;Despesas;Saldo\r\n"
				+ "Sem centro de custo;10,50;20,00;-9,50\r\n"
				+ "Total;10,50;20,00;-9,50\r\n");
	}

	@Test
	void porCategoriaComTotalPorTipo() {
		RelatorioPorCategoria relatorio = new RelatorioPorCategoria(DIA, DIA,
				new RelatorioPorCategoria.Grupo(Dinheiro.de("100"), List.of(new RelatorioPorCategoria.Item(null,
						null, Dinheiro.de("100"), new BigDecimal("100.00")))),
				new RelatorioPorCategoria.Grupo(Dinheiro.ZERO, List.of()));

		String csv = new String(RelatoriosCsv.porCategoria(relatorio), StandardCharsets.UTF_8);

		assertThat(csv).isEqualTo("﻿Tipo;Categoria;Valor;Percentual\r\n"
				+ "Receita;Sem categoria;100,00;100,00\r\n"
				+ "Receita;Total;100,00;100,00\r\n"
				+ "Despesa;Total;0,00;\r\n");
	}

}
