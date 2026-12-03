package br.com.juridora.financeiro;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import br.com.juridora.ApoioApi;
import br.com.juridora.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * HU32 – relatórios financeiros pela API, com PostgreSQL real e a aplicação conectada como
 * {@code app_user} (RLS valendo). Os lançamentos são de 2025: a data deles não pode ser futura.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RelatoriosIT {

	private static final String RELATORIOS = "/api/financeiro/relatorios";

	private static final String FLUXO = RELATORIOS + "/fluxo-de-caixa";

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	String proprietario;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		proprietario = api.token(api.cadastrarEscritorio().email());
	}

	/** CT180. */
	@Test
	void fluxoDeCaixaMensalComRealizadoPrevistoESaldos() {
		// Antes do período: R$ 800 no caixa e R$ 700 a receber vencidos.
		lancar("receitas", "1000", "2025-01-20", null, null);
		lancar("despesas", "200", "2025-01-25", null, null);
		UUID cliente = api.cliente(proprietario);
		criada(api.registrarContaReceber(proprietario, cliente, null, "700", "2025-01-10"));
		// No período.
		lancar("receitas", "500", "2025-02-10", null, null);
		lancar("despesas", "300", "2025-03-05", null, null);
		UUID receber = criada(api.registrarContaReceber(proprietario, cliente, null, "1000", "2025-03-15"));
		criada(api.registrarPagamento(proprietario, "contas-receber", receber, "400", "2025-03-16"));
		criada(api.registrarContaPagar(proprietario, "Locador", "250", "2025-04-10"));
		UUID cancelada = criada(api.registrarContaPagar(proprietario, "Gráfica", "100", "2025-04-20"));
		assertThat(api.acionar(proprietario, "/api/financeiro/contas-pagar/" + cancelada + "/cancelar"))
				.hasStatus(HttpStatus.OK);
		UUID paga = criada(api.registrarContaPagar(proprietario, "Cartório", "80", "2025-04-05"));
		criada(api.registrarPagamento(proprietario, "contas-pagar", paga, "80", "2025-04-05"));

		MvcTestResult fluxo = api.obter(proprietario, FLUXO + "?dataDe=2025-02-01&dataAte=2025-04-30");

		assertThat(fluxo).hasStatus(HttpStatus.OK);
		assertThat(campo(fluxo, "$.agrupamento")).isEqualTo("MES");
		valor(fluxo, "$.saldoAnterior", "800");
		valor(fluxo, "$.aReceberAnterior", "700");
		valor(fluxo, "$.aPagarAnterior", "0");
		assertThat(JsonPath.<List<String>>read(corpo(fluxo), "$.linhas[*].inicio"))
				.containsExactly("2025-02-01", "2025-03-01", "2025-04-01");
		assertThat(campo(fluxo, "$.linhas[1].fim")).isEqualTo("2025-03-31");
		linha(fluxo, 0, "500", "0", "500", "1300", "0", "0", "2000");
		linha(fluxo, 1, "400", "300", "100", "1400", "600", "0", "2700");
		linha(fluxo, 2, "0", "80", "-80", "1320", "0", "250", "2370");
		valor(fluxo, "$.totais.receitas", "900");
		valor(fluxo, "$.totais.despesas", "380");
		valor(fluxo, "$.totais.saldo", "520");
		valor(fluxo, "$.totais.saldoFinal", "1320");
		valor(fluxo, "$.totais.aReceber", "600");
		valor(fluxo, "$.totais.aPagar", "250");
		valor(fluxo, "$.totais.saldoProjetadoFinal", "2370");
	}

	/** CT181. */
	@Test
	void fluxoPorDiaPadroesELimites() {
		lancar("receitas", "10", "2025-03-02", null, null);

		MvcTestResult porDia = api.obter(proprietario, FLUXO + "?agrupamento=DIA&dataDe=2025-03-01&dataAte=2025-03-03");
		assertThat(porDia).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<String>>read(corpo(porDia), "$.linhas[*].fim"))
				.containsExactly("2025-03-01", "2025-03-02", "2025-03-03");
		valor(porDia, "$.linhas[2].saldoAcumulado", "10");

		MvcTestResult padrao = api.obter(proprietario, FLUXO);
		assertThat(padrao).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<?>>read(corpo(padrao), "$.linhas")).hasSize(12);
		assertThat(campo(padrao, "$.dataDe")).endsWith("-01-01");
		assertThat(campo(padrao, "$.dataAte")).endsWith("-12-31");
		MvcTestResult diasDoMes = api.obter(proprietario, FLUXO + "?agrupamento=DIA");
		assertThat(campo(diasDoMes, "$.dataDe")).endsWith("-01");

		assertThat(api.obter(proprietario, FLUXO + "?agrupamento=DIA&dataDe=2024-01-01&dataAte=2024-12-31"))
				.hasStatus(HttpStatus.OK);
		erro400(FLUXO + "?agrupamento=DIA&dataDe=2024-01-01&dataAte=2025-01-01");
		erro400(FLUXO + "?dataDe=2020-01-01&dataAte=2025-01-31");
		erro400(FLUXO + "?dataDe=2025-02-01&dataAte=2025-01-31");
		erro400(FLUXO + "?agrupamento=SEMANA");
		erro400(FLUXO + "?dataDe=31-01-2025");
		erro400(FLUXO + "?formato=pdf");
		erro400(RELATORIOS + "/por-categoria?dataDe=2025-02-01&dataAte=2025-01-31");
		erro400(RELATORIOS + "/por-centro-custo?dataDe=2025-02-01&dataAte=2025-01-31");
	}

	/** CT182. */
	@Test
	void receitasEDespesasPorCategoriaEPorCentroCusto() {
		UUID honorarios = categoria("Honorários", "RECEITA");
		UUID consultas = categoria("Consultas", "RECEITA");
		UUID aluguel = categoria("Aluguel", "DESPESA");
		UUID trabalhista = centro("Trabalhista");
		UUID civel = centro("Cível");
		lancar("receitas", "600", "2025-05-02", honorarios, trabalhista);
		lancar("receitas", "300", "2025-05-03", consultas, civel);
		lancar("receitas", "100", "2025-05-04", null, null);
		lancar("despesas", "400", "2025-05-05", aluguel, civel);
		lancar("receitas", "999", "2025-06-01", honorarios, trabalhista);
		// Recebimento de conta classificada: a receita gerada herda a classificação.
		UUID conta = criada(api.postar(proprietario, "/api/financeiro/contas-receber", """
				{"clienteId": "%s", "descricao": "Honorários", "valor": 500, "vencimento": "2025-05-10",
				 "categoriaId": "%s", "centroCustoId": "%s"}""".formatted(api.cliente(proprietario), honorarios,
				trabalhista)));
		criada(api.registrarPagamento(proprietario, "contas-receber", conta, "400", "2025-05-10"));

		MvcTestResult porCategoria = api.obter(proprietario,
				RELATORIOS + "/por-categoria?dataDe=2025-05-01&dataAte=2025-05-31");
		assertThat(porCategoria).hasStatus(HttpStatus.OK);
		valor(porCategoria, "$.receitas.total", "1400");
		assertThat(JsonPath.<List<String>>read(corpo(porCategoria), "$.receitas.itens[*].nome"))
				.containsExactly("Honorários", "Consultas", null);
		valor(porCategoria, "$.receitas.itens[0].valor", "1000");
		valor(porCategoria, "$.receitas.itens[0].percentual", "71.43");
		valor(porCategoria, "$.receitas.itens[2].percentual", "7.14");
		assertThat(campo(porCategoria, "$.receitas.itens[0].categoriaId")).isEqualTo(honorarios.toString());
		valor(porCategoria, "$.despesas.total", "400");
		valor(porCategoria, "$.despesas.itens[0].percentual", "100");

		MvcTestResult porCentro = api.obter(proprietario,
				RELATORIOS + "/por-centro-custo?dataDe=2025-05-01&dataAte=2025-05-31");
		assertThat(porCentro).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<String>>read(corpo(porCentro), "$.itens[*].nome"))
				.containsExactly("Cível", "Trabalhista", null);
		valor(porCentro, "$.itens[0].saldo", "-100");
		valor(porCentro, "$.itens[1].receitas", "1000");
		valor(porCentro, "$.itens[2].receitas", "100");
		valor(porCentro, "$.receitas", "1400");
		valor(porCentro, "$.despesas", "400");
		valor(porCentro, "$.saldo", "1000");
	}

	/** CT183. */
	@Test
	void exportaEmCsvPeloParametroOuPeloAccept() {
		UUID categoria = categoria("Honorários; êxito", "RECEITA");
		lancar("receitas", "1234.5", "2025-05-02", categoria, null);

		MvcTestResult fluxo = api.obter(proprietario, FLUXO + "?formato=csv&dataDe=2025-05-01&dataAte=2025-05-31");
		assertThat(fluxo).hasStatus(HttpStatus.OK);
		assertThat(fluxo.getResponse().getContentType()).isEqualTo("text/csv;charset=UTF-8");
		assertThat(fluxo.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION))
				.isEqualTo("attachment; filename=\"fluxo-de-caixa_2025-05-01_2025-05-31.csv\"");
		String csv = texto(fluxo);
		assertThat(csv).startsWith("﻿Início;Fim;Receitas;Despesas;Saldo;Saldo acumulado;A receber;A pagar;"
				+ "Saldo projetado\r\n");
		assertThat(csv).contains("\r\n01/05/2025;31/05/2025;1234,50;0,00;1234,50;1234,50;0,00;0,00;1234,50\r\n")
				.endsWith("Total;;1234,50;0,00;1234,50;1234,50;0,00;0,00;1234,50\r\n");

		MvcTestResult porCategoria = mvc.get()
				.uri(RELATORIOS + "/por-categoria?dataDe=2025-05-01&dataAte=2025-05-31")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + proprietario)
				.header(HttpHeaders.ACCEPT, "text/csv")
				.exchange();
		assertThat(porCategoria).hasStatus(HttpStatus.OK);
		assertThat(texto(porCategoria)).contains("Receita;\"Honorários; êxito\";1234,50;100,00\r\n");

		MvcTestResult porCentro = api.obter(proprietario, RELATORIOS + "/por-centro-custo?formato=CSV");
		assertThat(porCentro).hasStatus(HttpStatus.OK);
		assertThat(texto(porCentro)).startsWith("﻿Centro de custo;Receitas;Despesas;Saldo\r\n");

		MvcTestResult erro = mvc.get().uri(FLUXO + "?dataDe=2025-02-01&dataAte=2025-01-31")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + proprietario)
				.header(HttpHeaders.ACCEPT, "text/csv")
				.exchange();
		assertThat(erro).hasStatus(HttpStatus.BAD_REQUEST);
	}

	/** CT184. */
	@Test
	void naoMostraDadosDeOutroEscritorio() {
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID categoria = api.categoria(outro, "RECEITA");
		lancarCom(outro, "receitas", "500", "2025-05-02", categoria, api.centroCusto(outro));
		criada(api.registrarContaPagar(outro, "Fornecedor", "90", "2025-05-20"));

		MvcTestResult fluxo = api.obter(proprietario, FLUXO + "?dataDe=2025-05-01&dataAte=2025-05-31");
		valor(fluxo, "$.totais.receitas", "0");
		valor(fluxo, "$.totais.aPagar", "0");
		valor(fluxo, "$.totais.saldoProjetadoFinal", "0");
		MvcTestResult porCategoria = api.obter(proprietario,
				RELATORIOS + "/por-categoria?dataDe=2025-05-01&dataAte=2025-05-31");
		assertThat(JsonPath.<List<?>>read(corpo(porCategoria), "$.receitas.itens")).isEmpty();
		MvcTestResult porCentro = api.obter(proprietario,
				RELATORIOS + "/por-centro-custo?dataDe=2025-05-01&dataAte=2025-05-31");
		assertThat(JsonPath.<List<?>>read(corpo(porCentro), "$.itens")).isEmpty();

		valor(api.obter(outro, FLUXO + "?dataDe=2025-05-01&dataAte=2025-05-31"), "$.totais.receitas", "500");
	}

	private void lancar(String lancamentos, String valor, String data, UUID categoriaId, UUID centroCustoId) {
		lancarCom(proprietario, lancamentos, valor, data, categoriaId, centroCustoId);
	}

	private void lancarCom(String token, String lancamentos, String valor, String data, UUID categoriaId,
			UUID centroCustoId) {
		criada(api.postar(token, "/api/financeiro/" + lancamentos, """
				{"descricao": "Lançamento", "valor": %s, "data": "%s", "categoriaId": %s, "centroCustoId": %s}"""
				.formatted(valor, data, json(categoriaId), json(centroCustoId))));
	}

	private UUID categoria(String nome, String tipo) {
		return criada(api.criarCategoria(proprietario, nome, tipo));
	}

	private UUID centro(String nome) {
		return criada(api.criarCentroCusto(proprietario, nome));
	}

	private void erro400(String uri) {
		MvcTestResult resposta = api.obter(proprietario, uri);
		assertThat(resposta).as(uri).hasStatus(HttpStatus.BAD_REQUEST);
	}

	private static UUID criada(MvcTestResult resposta) {
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	/** receitas, despesas, saldo, acumulado, a receber, a pagar e projetado da linha. */
	private static void linha(MvcTestResult fluxo, int indice, String... valores) {
		String[] campos = { "receitas", "despesas", "saldo", "saldoAcumulado", "aReceber", "aPagar",
				"saldoProjetado" };
		for (int i = 0; i < campos.length; i++) {
			valor(fluxo, "$.linhas[" + indice + "]." + campos[i], valores[i]);
		}
	}

	private static void valor(MvcTestResult resposta, String caminho, String esperado) {
		assertThat(new BigDecimal(campo(resposta, caminho))).as(caminho).isEqualByComparingTo(esperado);
	}

	private static String texto(MvcTestResult resposta) {
		return new String(resposta.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
	}

	private static String json(UUID id) {
		return id == null ? "null" : "\"" + id + "\"";
	}

}
