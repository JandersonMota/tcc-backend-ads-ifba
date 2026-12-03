package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import br.com.juridora.financeiro.aplicacao.consulta.FluxoDeCaixa;
import br.com.juridora.financeiro.aplicacao.consulta.RelatorioPorCategoria;
import br.com.juridora.financeiro.aplicacao.consulta.RelatorioPorCentroCusto;

/**
 * Os relatórios (HU32) em CSV para planilha em português: UTF-8 com BOM (o Excel reconhece os
 * acentos), separador {@code ;}, vírgula decimal, datas {@code dd/MM/aaaa} e linhas com CRLF (RFC
 * 4180). Texto com separador, aspas ou quebra de linha vai entre aspas; texto que começa com
 * {@code = + - @}, tabulação ou retorno ganha um apóstrofo na frente, para a planilha não o executar
 * como fórmula (injeção de CSV, OWASP).
 */
final class RelatoriosCsv {

	private static final String BOM = "﻿";

	private static final String SEPARADOR = ";";

	private static final String FIM_DE_LINHA = "\r\n";

	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private RelatoriosCsv() {
	}

	static byte[] fluxoDeCaixa(FluxoDeCaixa fluxo) {
		Stream.Builder<List<String>> linhas = Stream.builder();
		linhas.add(List.of("Início", "Fim", "Receitas", "Despesas", "Saldo", "Saldo acumulado", "A receber", "A pagar",
				"Saldo projetado"));
		linhas.add(List.of("Antes do período", "", "", "", "", numero(fluxo.saldoAnterior().valor()),
				numero(fluxo.aReceberAnterior().valor()), numero(fluxo.aPagarAnterior().valor()),
				numero(fluxo.saldoAnterior().somar(fluxo.aReceberAnterior()).subtrair(fluxo.aPagarAnterior()).valor())));
		for (FluxoDeCaixa.Linha linha : fluxo.linhas()) {
			linhas.add(List.of(data(linha.inicio()), data(linha.fim()), numero(linha.receitas().valor()),
					numero(linha.despesas().valor()), numero(linha.saldo().valor()),
					numero(linha.saldoAcumulado().valor()), numero(linha.aReceber().valor()),
					numero(linha.aPagar().valor()), numero(linha.saldoProjetado().valor())));
		}
		FluxoDeCaixa.Totais totais = fluxo.totais();
		linhas.add(List.of("Total", "", numero(totais.receitas().valor()), numero(totais.despesas().valor()),
				numero(totais.saldo().valor()), numero(totais.saldoFinal().valor()), numero(totais.aReceber().valor()),
				numero(totais.aPagar().valor()), numero(totais.saldoProjetadoFinal().valor())));
		return arquivo(linhas.build());
	}

	static byte[] porCategoria(RelatorioPorCategoria relatorio) {
		Stream.Builder<List<String>> linhas = Stream.builder();
		linhas.add(List.of("Tipo", "Categoria", "Valor", "Percentual"));
		grupo(linhas, "Receita", relatorio.receitas());
		grupo(linhas, "Despesa", relatorio.despesas());
		return arquivo(linhas.build());
	}

	static byte[] porCentroCusto(RelatorioPorCentroCusto relatorio) {
		Stream.Builder<List<String>> linhas = Stream.builder();
		linhas.add(List.of("Centro de custo", "Receitas", "Despesas", "Saldo"));
		for (RelatorioPorCentroCusto.Item item : relatorio.itens()) {
			linhas.add(List.of(item.nome() == null ? "Sem centro de custo" : item.nome(),
					numero(item.receitas().valor()), numero(item.despesas().valor()), numero(item.saldo().valor())));
		}
		linhas.add(List.of("Total", numero(relatorio.receitas().valor()), numero(relatorio.despesas().valor()),
				numero(relatorio.saldo().valor())));
		return arquivo(linhas.build());
	}

	private static void grupo(Stream.Builder<List<String>> linhas, String tipo, RelatorioPorCategoria.Grupo grupo) {
		for (RelatorioPorCategoria.Item item : grupo.itens()) {
			linhas.add(List.of(tipo, item.nome() == null ? "Sem categoria" : item.nome(), numero(item.valor().valor()),
					numero(item.percentual())));
		}
		linhas.add(List.of(tipo, "Total", numero(grupo.total().valor()), grupo.itens().isEmpty() ? "" : "100,00"));
	}

	private static byte[] arquivo(Stream<List<String>> linhas) {
		String texto = linhas
				.map(campos -> campos.stream().map(RelatoriosCsv::campo).collect(Collectors.joining(SEPARADOR)))
				.collect(Collectors.joining(FIM_DE_LINHA, BOM, FIM_DE_LINHA));
		return texto.getBytes(StandardCharsets.UTF_8);
	}

	/** Campo de texto escapado; números e datas já vêm prontos e passam sem mudança. */
	static String campo(String valor) {
		String texto = valor;
		if (!texto.isEmpty() && "=+-@\t\r".indexOf(texto.charAt(0)) >= 0 && !numerico(texto)) {
			texto = "'" + texto;
		}
		if (texto.contains(SEPARADOR) || texto.contains("\"") || texto.contains("\n") || texto.contains("\r")) {
			texto = "\"" + texto.replace("\"", "\"\"") + "\"";
		}
		return texto;
	}

	/** Os números gerados aqui (ex.: {@code -1500,50}) não são fórmula. */
	private static boolean numerico(String texto) {
		return texto.matches("-?\\d+(,\\d+)?");
	}

	private static String numero(BigDecimal valor) {
		return valor.toPlainString().replace('.', ',');
	}

	private static String data(LocalDate data) {
		return data.format(DATA);
	}

}
