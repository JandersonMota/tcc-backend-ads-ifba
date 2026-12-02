package br.com.juridora.financeiro;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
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
 * HU31 (primeira parte) – categorias de receitas e despesas e centros de custo, e a classificação das
 * contas e dos lançamentos, com PostgreSQL real e a aplicação conectada como {@code app_user} (RLS
 * valendo).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ClassificacoesIT {

	private static final String CATEGORIAS = "/api/financeiro/categorias";

	private static final String CENTROS = "/api/financeiro/centros-custo";

	private static final String CONTAS_RECEBER = "/api/financeiro/contas-receber";

	private static final String CONTAS_PAGAR = "/api/financeiro/contas-pagar";

	private static final String RECEITAS = "/api/financeiro/receitas";

	private static final String DESPESAS = "/api/financeiro/despesas";

	private static final String HOJE = LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString();

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	String proprietario;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		proprietario = api.token(api.cadastrarEscritorio().email());
	}

	// --------------------------------------------------------------- cadastros

	@Test
	void criaListaRenomeiaEExcluiCategorias() {
		MvcTestResult honorarios = api.criarCategoria(proprietario, "  Honorários ", "RECEITA");
		assertThat(honorarios).hasStatus(HttpStatus.CREATED);
		String id = campo(honorarios, "$.id");
		assertThat(honorarios.getResponse().getHeader(HttpHeaders.LOCATION)).endsWith(CATEGORIAS + "/" + id);
		assertThat(campo(honorarios, "$.nome")).isEqualTo("Honorários");
		assertThat(campo(honorarios, "$.tipo")).isEqualTo("RECEITA");
		UUID aluguel = UUID.fromString(campo(api.criarCategoria(proprietario, "Aluguel", "DESPESA"), "$.id"));

		// Nome único por tipo, sem diferenciar maiúsculas; o mesmo nome no outro tipo pode.
		MvcTestResult repetida = api.criarCategoria(proprietario, "HONORÁRIOS", "RECEITA");
		assertThat(repetida).hasStatus(HttpStatus.CONFLICT);
		assertThat(campo(repetida, "$.type")).isEqualTo("/problemas/categoria-ja-existe");
		assertThat(api.criarCategoria(proprietario, "Honorários", "DESPESA")).hasStatus(HttpStatus.CREATED);

		assertThat(api.postar(proprietario, CATEGORIAS, "{\"nome\": \"Sem tipo\"}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.criarCategoria(proprietario, " ", "RECEITA")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.criarCategoria(proprietario, "x".repeat(101), "RECEITA")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.criarCategoria(proprietario, "Outra", "INVESTIMENTO")).hasStatus(HttpStatus.BAD_REQUEST);

		List<String> deReceita = JsonPath.read(corpo(api.obter(proprietario, CATEGORIAS + "?tipo=RECEITA")),
				"$[*].nome");
		assertThat(deReceita).containsExactly("Honorários");
		List<String> todas = JsonPath.read(corpo(api.obter(proprietario, CATEGORIAS)), "$[*].tipo");
		assertThat(todas).as("por nome; no mesmo nome, por tipo").containsExactly("DESPESA", "DESPESA", "RECEITA");

		MvcTestResult renomeada = api.alterar(proprietario, CATEGORIAS + "/" + id, """
				{"nome": "Honorários contratuais", "tipo": "DESPESA"}""");
		assertThat(renomeada).hasStatus(HttpStatus.OK);
		assertThat(campo(renomeada, "$.nome")).isEqualTo("Honorários contratuais");
		assertThat(campo(renomeada, "$.tipo")).as("o tipo não muda").isEqualTo("RECEITA");
		assertThat(api.alterar(proprietario, CATEGORIAS + "/" + aluguel, "{\"nome\": \"honorários\"}"))
				.hasStatus(HttpStatus.CONFLICT);

		assertThat(api.excluir(proprietario, CATEGORIAS + "/" + id)).hasStatus(HttpStatus.NO_CONTENT);
		MvcTestResult excluida = api.obter(proprietario, CATEGORIAS + "/" + id);
		assertThat(excluida).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(excluida, "$.type")).isEqualTo("/problemas/categoria-nao-encontrada");
	}

	@Test
	void criaListaRenomeiaEExcluiCentrosDeCusto() {
		MvcTestResult trabalhista = api.criarCentroCusto(proprietario, "Trabalhista");
		assertThat(trabalhista).hasStatus(HttpStatus.CREATED);
		String id = campo(trabalhista, "$.id");
		api.criarCentroCusto(proprietario, "Cível");

		MvcTestResult repetido = api.criarCentroCusto(proprietario, "trabalhista");
		assertThat(repetido).hasStatus(HttpStatus.CONFLICT);
		assertThat(campo(repetido, "$.type")).isEqualTo("/problemas/centro-custo-ja-existe");
		assertThat(api.criarCentroCusto(proprietario, "")).hasStatus(HttpStatus.BAD_REQUEST);

		List<String> nomes = JsonPath.read(corpo(api.obter(proprietario, CENTROS)), "$[*].nome");
		assertThat(nomes).containsExactly("Cível", "Trabalhista");

		assertThat(campo(api.alterar(proprietario, CENTROS + "/" + id, "{\"nome\": \"Trabalhista e Previdenciário\"}"),
				"$.nome")).isEqualTo("Trabalhista e Previdenciário");
		assertThat(api.excluir(proprietario, CENTROS + "/" + id)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.obter(proprietario, CENTROS + "/" + id)).hasStatus(HttpStatus.NOT_FOUND);
	}

	// ---------------------------------------------------------- classificação

	@Test
	void classificaContasELancamentosConferindoOTipoDaCategoria() {
		UUID deReceita = api.categoria(proprietario, "RECEITA");
		UUID deDespesa = api.categoria(proprietario, "DESPESA");
		UUID centro = api.centroCusto(proprietario);
		UUID cliente = api.cliente(proprietario);

		MvcTestResult conta = contaReceber(cliente, deReceita, centro);
		assertThat(conta).hasStatus(HttpStatus.CREATED);
		assertThat(campo(conta, "$.categoriaId")).isEqualTo(deReceita.toString());
		assertThat(campo(conta, "$.centroCustoId")).isEqualTo(centro.toString());
		contaReceber(cliente, null, null);

		// Categoria do outro tipo, inexistente ou de outro escritório; centro de custo inexistente.
		MvcTestResult doOutroTipo = contaReceber(cliente, deDespesa, null);
		assertThat(doOutroTipo).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat(campo(doOutroTipo, "$.type")).isEqualTo("/problemas/categoria-nao-vinculavel");
		assertThat(contaReceber(cliente, UUID.randomUUID(), null)).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		String outro = api.token(api.cadastrarEscritorio().email());
		assertThat(contaReceber(cliente, api.categoria(outro, "RECEITA"), null))
				.hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		MvcTestResult semCentro = contaReceber(cliente, null, UUID.randomUUID());
		assertThat(semCentro).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat(campo(semCentro, "$.type")).isEqualTo("/problemas/centro-custo-nao-vinculavel");

		assertThat(api.postar(proprietario, CONTAS_PAGAR, """
				{"fornecedor": "Imobiliária", "descricao": "Aluguel", "valor": 2300, "vencimento": "%s",
				 "categoriaId": "%s"}""".formatted(HOJE, deReceita))).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		MvcTestResult aPagar = api.postar(proprietario, CONTAS_PAGAR, """
				{"fornecedor": "Imobiliária", "descricao": "Aluguel", "valor": 2300, "vencimento": "%s",
				 "categoriaId": "%s", "centroCustoId": "%s"}""".formatted(HOJE, deDespesa, centro));
		assertThat(aPagar).hasStatus(HttpStatus.CREATED);

		// Avulsas: categoria do tipo do lançamento.
		assertThat(lancamento(RECEITAS, deDespesa, null)).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		MvcTestResult despesa = lancamento(DESPESAS, deDespesa, centro);
		assertThat(despesa).hasStatus(HttpStatus.CREATED);
		assertThat(campo(despesa, "$.categoriaId")).isEqualTo(deDespesa.toString());

		// Editar sem a classificação a tira.
		MvcTestResult semClassificacao = api.alterar(proprietario, DESPESAS + "/" + campo(despesa, "$.id"), """
				{"descricao": "Papelaria", "valor": 80, "data": "%s"}""".formatted(HOJE));
		assertThat(semClassificacao).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<Object>read(corpo(semClassificacao), "$.categoriaId")).isNull();

		// Filtros das listas.
		assertThat(ids(CONTAS_RECEBER + "?categoriaId=" + deReceita)).containsExactly(campo(conta, "$.id"));
		assertThat(ids(CONTAS_PAGAR + "?centroCustoId=" + centro)).containsExactly(campo(aPagar, "$.id"));
		assertThat(ids(CONTAS_RECEBER + "?centroCustoId=" + UUID.randomUUID())).isEmpty();
	}

	@Test
	void receitaGeradaHerdaAClassificacaoEAcompanhaAReclassificacaoDaConta() {
		UUID honorarios = api.categoria(proprietario, "RECEITA");
		UUID exito = api.categoria(proprietario, "RECEITA");
		UUID consultoria = api.categoria(proprietario, "RECEITA");
		UUID centro = api.centroCusto(proprietario);
		UUID cliente = api.cliente(proprietario);
		String conta = CONTAS_RECEBER + "/" + campo(contaReceber(cliente, honorarios, centro), "$.id");

		UUID primeiro = UUID.fromString(campo(api.registrarPagamento(proprietario, "contas-receber",
				UUID.fromString(conta.substring(conta.lastIndexOf('/') + 1)), "100", HOJE), "$.id"));
		Map<String, Object> receita = receitaDoPagamento(primeiro);
		assertThat(receita).containsEntry("categoriaId", honorarios.toString())
				.containsEntry("centroCustoId", centro.toString());

		// Conta aberta: a edição troca a classificação, e a receita já gerada acompanha.
		assertThat(api.alterar(proprietario, conta, """
				{"clienteId": "%s", "descricao": "Parcela", "valor": 500, "vencimento": "%s", "categoriaId": "%s"}"""
				.formatted(cliente, HOJE, exito))).hasStatus(HttpStatus.OK);
		assertThat(receitaDoPagamento(primeiro)).containsEntry("categoriaId", exito.toString())
				.containsEntry("centroCustoId", null);

		// Paga: não é editada (RN21), mas é reclassificada.
		UUID segundo = UUID.fromString(campo(api.registrarPagamento(proprietario, "contas-receber",
				UUID.fromString(conta.substring(conta.lastIndexOf('/') + 1)), "400", HOJE), "$.id"));
		assertThat(campo(api.obter(proprietario, conta), "$.status")).isEqualTo("PAGA");
		assertThat(api.alterar(proprietario, conta, """
				{"clienteId": "%s", "descricao": "Parcela", "valor": 500, "vencimento": "%s", "categoriaId": "%s"}"""
				.formatted(cliente, HOJE, consultoria))).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);

		MvcTestResult classificada = api.alterar(proprietario, conta + "/classificacao", """
				{"categoriaId": "%s", "centroCustoId": "%s"}""".formatted(consultoria, centro));
		assertThat(classificada).hasStatus(HttpStatus.OK);
		assertThat(campo(classificada, "$.categoriaId")).isEqualTo(consultoria.toString());
		assertThat(campo(classificada, "$.status")).isEqualTo("PAGA");
		for (UUID pagamento : List.of(primeiro, segundo)) {
			assertThat(receitaDoPagamento(pagamento)).containsEntry("categoriaId", consultoria.toString())
					.containsEntry("centroCustoId", centro.toString());
		}
		assertThat(ids(RECEITAS + "?categoriaId=" + consultoria)).hasSize(2);

		// Categoria de despesa numa conta a receber; corpo vazio tira a classificação.
		assertThat(api.alterar(proprietario, conta + "/classificacao", """
				{"categoriaId": "%s"}""".formatted(api.categoria(proprietario, "DESPESA"))))
				.hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat(JsonPath.<Object>read(corpo(api.alterar(proprietario, conta + "/classificacao", "{}")),
				"$.categoriaId")).isNull();
		assertThat(receitaDoPagamento(primeiro)).containsEntry("categoriaId", null);
	}

	@Test
	void categoriaECentroDeCustoEmUsoNaoSaem() {
		UUID categoria = api.categoria(proprietario, "DESPESA");
		UUID centro = api.centroCusto(proprietario);
		String despesa = DESPESAS + "/" + campo(lancamento(DESPESAS, categoria, centro), "$.id");

		MvcTestResult categoriaEmUso = api.excluir(proprietario, CATEGORIAS + "/" + categoria);
		assertThat(categoriaEmUso).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat(campo(categoriaEmUso, "$.type")).isEqualTo("/problemas/categoria-em-uso");
		MvcTestResult centroEmUso = api.excluir(proprietario, CENTROS + "/" + centro);
		assertThat(centroEmUso).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat(campo(centroEmUso, "$.type")).isEqualTo("/problemas/centro-custo-em-uso");

		// Renomear não mexe nos registros; depois de liberados, saem.
		assertThat(api.alterar(proprietario, CATEGORIAS + "/" + categoria, "{\"nome\": \"Escritório\"}"))
				.hasStatus(HttpStatus.OK);
		assertThat(campo(api.obter(proprietario, despesa), "$.categoriaId")).isEqualTo(categoria.toString());
		assertThat(api.excluir(proprietario, despesa)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.excluir(proprietario, CATEGORIAS + "/" + categoria)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.excluir(proprietario, CENTROS + "/" + centro)).hasStatus(HttpStatus.NO_CONTENT);
	}

	@Test
	void categoriaECentroDeCustoDeOutroEscritorioRespondem404() {
		String outro = api.token(api.cadastrarEscritorio().email());
		String categoria = CATEGORIAS + "/" + api.categoria(outro, "RECEITA");
		String centro = CENTROS + "/" + api.centroCusto(outro);

		for (String uri : List.of(categoria, centro)) {
			assertThat(api.obter(proprietario, uri)).hasStatus(HttpStatus.NOT_FOUND);
			assertThat(api.alterar(proprietario, uri, "{\"nome\": \"Invadido\"}")).hasStatus(HttpStatus.NOT_FOUND);
			assertThat(api.excluir(proprietario, uri)).hasStatus(HttpStatus.NOT_FOUND);
			assertThat(api.obter(outro, uri)).hasStatus(HttpStatus.OK);
		}
		assertThat(api.obter(proprietario, CATEGORIAS)).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<Object>>read(corpo(api.obter(proprietario, CATEGORIAS)), "$")).isEmpty();
	}

	@Test
	void cadaMudancaFicaNaAuditoria() {
		UUID categoria = api.categoria(proprietario, "RECEITA");
		api.alterar(proprietario, CATEGORIAS + "/" + categoria, "{\"nome\": \"Êxito\"}");
		api.excluir(proprietario, CATEGORIAS + "/" + categoria);
		UUID centro = api.centroCusto(proprietario);
		String conta = campo(api.registrarContaPagar(proprietario, "Fornecedor", "100", HOJE), "$.id");
		api.alterar(proprietario, CONTAS_PAGAR + "/" + conta + "/classificacao",
				"{\"centroCustoId\": \"" + centro + "\"}");

		List<Map<String, Object>> daCategoria = api.registrosDeAuditoria(proprietario,
				"entidade=CATEGORIA&entidadeId=" + categoria, 3);
		assertThat(daCategoria).extracting(registro -> registro.get("acao"))
				.containsExactly("CATEGORIA_EXCLUIDA", "CATEGORIA_RENOMEADA", "CATEGORIA_CRIADA");
		assertThat(corpo(api.auditoria(proprietario, "entidade=CATEGORIA&acao=CATEGORIA_RENOMEADA")))
				.contains("\"nome\":\"Êxito\"");
		api.registrosDeAuditoria(proprietario, "entidade=CENTRO_CUSTO&entidadeId=" + centro, 1);

		List<Map<String, Object>> daConta = api.registrosDeAuditoria(proprietario,
				"entidade=CONTA_PAGAR&acao=CONTA_PAGAR_ALTERADA&entidadeId=" + conta, 1);
		assertThat(daConta.getFirst().toString()).contains("centroCustoId=" + centro);
	}

	// ----------------------------------------------------------------- apoio

	private MvcTestResult contaReceber(UUID cliente, UUID categoria, UUID centro) {
		return api.postar(proprietario, CONTAS_RECEBER, """
				{"clienteId": "%s", "descricao": "Parcela", "valor": 500, "vencimento": "%s",
				 "categoriaId": %s, "centroCustoId": %s}""".formatted(cliente, HOJE, json(categoria), json(centro)));
	}

	private MvcTestResult lancamento(String lancamentos, UUID categoria, UUID centro) {
		return api.postar(proprietario, lancamentos, """
				{"descricao": "Avulso", "valor": 50, "data": "%s", "categoriaId": %s, "centroCustoId": %s}"""
				.formatted(HOJE, json(categoria), json(centro)));
	}

	private Map<String, Object> receitaDoPagamento(UUID pagamento) {
		List<Map<String, Object>> receitas = JsonPath.read(corpo(api.obter(proprietario, RECEITAS + "?size=100")),
				"$.content[?(@.pagamentoId == '" + pagamento + "')]");
		assertThat(receitas).hasSize(1);
		return receitas.getFirst();
	}

	private List<String> ids(String uri) {
		MvcTestResult resposta = api.obter(proprietario, uri);
		assertThat(resposta).hasStatus(HttpStatus.OK);
		return JsonPath.read(corpo(resposta), "$.content[*].id");
	}

	private static String json(UUID id) {
		return id == null ? "null" : "\"" + id + "\"";
	}

}
