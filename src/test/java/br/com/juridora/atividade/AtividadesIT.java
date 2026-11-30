package br.com.juridora.atividade;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.juridora.ApoioApi;
import br.com.juridora.ApoioApi.Cadastro;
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
 * HU18 – atividades pela API, com PostgreSQL real e a aplicação conectada como {@code app_user}
 * (RLS valendo), e o desvínculo quando o cliente ou o processo é excluído.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AtividadesIT {

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	Cadastro escritorio;

	String proprietario;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		escritorio = api.cadastrarEscritorio();
		proprietario = api.token(escritorio.email());
	}

	@Test
	void criaComTodosOsDadosEDetalha() {
		UUID cliente = api.cliente(proprietario);
		UUID processo = api.processo(proprietario);

		MvcTestResult criada = api.postar(proprietario, "/api/atividades", """
				{"titulo": "  Protocolar contestação ", "descricao": "Prazo de 15 dias", "tipo": "Petição",
				 "prioridade": "ALTA", "prazo": "2026-12-05", "clienteId": "%s", "processoId": "%s"}"""
				.formatted(cliente, processo));

		assertThat(criada).hasStatus(HttpStatus.CREATED);
		String id = campo(criada, "$.id");
		assertThat(criada.getResponse().getHeader(HttpHeaders.LOCATION)).endsWith("/api/atividades/" + id);
		assertThat(campo(criada, "$.titulo")).isEqualTo("Protocolar contestação");
		assertThat(campo(criada, "$.status")).isEqualTo("A_FAZER");
		assertThat(campo(criada, "$.prioridade")).isEqualTo("ALTA");
		assertThat(campo(criada, "$.responsavelId")).isEqualTo(escritorio.usuarioId().toString());
		assertThat(campo(criada, "$.criadaPor")).isEqualTo(escritorio.usuarioId().toString());

		MvcTestResult detalhe = api.obter(proprietario, "/api/atividades/" + id);
		assertThat(detalhe).hasStatus(HttpStatus.OK);
		assertThat(campo(detalhe, "$.prazo")).isEqualTo("2026-12-05");
		assertThat(campo(detalhe, "$.clienteId")).isEqualTo(cliente.toString());
		assertThat(campo(detalhe, "$.processoId")).isEqualTo(processo.toString());
	}

	@Test
	void semVinculoEPrioridadeMediaPorPadrao() {
		MvcTestResult criada = api.criarAtividade(proprietario, "Reunião interna", null, null);

		assertThat(criada).hasStatus(HttpStatus.CREATED);
		assertThat(campo(criada, "$.prioridade")).isEqualTo("MEDIA");
		assertThat(JsonPath.<Object>read(corpo(criada), "$.clienteId")).isNull();
		assertThat(JsonPath.<Object>read(corpo(criada), "$.processoId")).isNull();
	}

	@Test
	void dadosInvalidosRespondem400() {
		assertThat(api.criarAtividade(proprietario, "  ", null, null)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.criarAtividade(proprietario, "x".repeat(201), null, null)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, "/api/atividades", "{\"titulo\": \"T\", \"prioridade\": \"URGENTE\"}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, "/api/atividades", "{\"titulo\": \"T\", \"prazo\": \"2026-02-30\"}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, "/api/atividades", "{\"titulo\": \"T\", \"clienteId\": \"abc\"}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void soClienteAtivoEProcessoNaoDesativadoEntram() {
		UUID desativado = api.cliente(proprietario);
		api.acionar(proprietario, "/api/clientes/" + desativado + "/desativar");
		UUID processoDesativado = api.processo(proprietario);
		api.acionar(proprietario, "/api/processos/" + processoDesativado + "/desativar");
		UUID suspenso = api.processo(proprietario);
		api.acionar(proprietario, "/api/processos/" + suspenso + "/suspender");
		String outro = api.token(api.cadastrarEscritorio().email());

		assertProblema(api.criarAtividade(proprietario, "A", desativado, null), "cliente-nao-vinculavel");
		assertProblema(api.criarAtividade(proprietario, "A", api.cliente(outro), null), "cliente-nao-vinculavel");
		assertProblema(api.criarAtividade(proprietario, "A", null, processoDesativado), "processo-nao-vinculavel");
		assertProblema(api.criarAtividade(proprietario, "A", null, api.processo(outro)), "processo-nao-vinculavel");
		assertThat(api.criarAtividade(proprietario, "A", null, suspenso)).hasStatus(HttpStatus.CREATED);
	}

	@Test
	void clienteEProcessoSaoIndependentes() {
		UUID cliente = api.cliente(proprietario);
		// O cliente não está vinculado ao processo: a atividade aceita os dois mesmo assim.
		assertThat(api.criarAtividade(proprietario, "A", cliente, api.processo(proprietario)))
				.hasStatus(HttpStatus.CREATED);
	}

	@Test
	void editaSubstituindoTudoEOVinculoAntigoContinuaMesmoDesativado() {
		UUID cliente = api.cliente(proprietario);
		String atividade = "/api/atividades/" + campo(api.criarAtividade(proprietario, "Petição", cliente, null),
				"$.id");
		api.acionar(proprietario, "/api/clientes/" + cliente + "/desativar");

		MvcTestResult mantido = api.alterar(proprietario, atividade, """
				{"titulo": "Petição inicial", "prioridade": "BAIXA", "clienteId": "%s"}""".formatted(cliente));
		assertThat(mantido).hasStatus(HttpStatus.OK);
		assertThat(campo(mantido, "$.titulo")).isEqualTo("Petição inicial");
		assertThat(campo(mantido, "$.clienteId")).isEqualTo(cliente.toString());

		MvcTestResult semVinculo = api.alterar(proprietario, atividade, "{\"titulo\": \"Petição inicial\"}");
		assertThat(semVinculo).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<Object>read(corpo(semVinculo), "$.clienteId")).isNull();
		assertThat(campo(semVinculo, "$.prioridade")).isEqualTo("MEDIA");
		// Fora da atividade, o cliente desativado não volta.
		assertProblema(api.alterar(proprietario, atividade, """
				{"titulo": "Petição inicial", "clienteId": "%s"}""".formatted(cliente)), "cliente-nao-vinculavel");
	}

	@Test
	void listaDaMaisRecenteEFiltraPorClienteEProcesso() {
		UUID cliente = api.cliente(proprietario);
		UUID processo = api.processo(proprietario);
		String primeira = campo(api.criarAtividade(proprietario, "Primeira", cliente, null), "$.id");
		String segunda = campo(api.criarAtividade(proprietario, "Segunda", cliente, processo), "$.id");
		String terceira = campo(api.criarAtividade(proprietario, "Terceira", null, processo), "$.id");

		assertThat(ids("")).containsExactly(terceira, segunda, primeira);
		assertThat(ids("?clienteId=" + cliente)).containsExactly(segunda, primeira);
		assertThat(ids("?processoId=" + processo)).containsExactly(terceira, segunda);
		assertThat(ids("?clienteId=" + cliente + "&processoId=" + processo)).containsExactly(segunda);
		assertThat(ids("?sort=titulo,asc")).containsExactly(primeira, segunda, terceira);
	}

	@Test
	void excluirClienteOuProcessoDesvinculaAsAtividades() {
		UUID cliente = api.cliente(proprietario);
		UUID processo = api.processo(proprietario);
		String atividade = "/api/atividades/" + campo(api.criarAtividade(proprietario, "A", cliente, processo),
				"$.id");

		assertThat(api.excluir(proprietario, "/api/clientes/" + cliente)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.excluir(proprietario, "/api/processos/" + processo)).hasStatus(HttpStatus.NO_CONTENT);

		await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
			MvcTestResult detalhe = api.obter(proprietario, atividade);
			assertThat(detalhe).hasStatus(HttpStatus.OK);
			assertThat(JsonPath.<Object>read(corpo(detalhe), "$.clienteId")).isNull();
			assertThat(JsonPath.<Object>read(corpo(detalhe), "$.processoId")).isNull();
		});
		assertThat(campo(api.obter(proprietario, atividade), "$.titulo")).isEqualTo("A");
	}

	@Test
	void excluiDeVez() {
		String atividade = "/api/atividades/" + api.atividade(proprietario);

		assertThat(api.excluir(proprietario, atividade)).hasStatus(HttpStatus.NO_CONTENT);
		MvcTestResult depois = api.obter(proprietario, atividade);
		assertThat(depois).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(depois, "$.type")).isEqualTo("/problemas/atividade-nao-encontrada");
	}

	@Test
	void atividadeDeOutroEscritorioNaoApareceEResponde404() {
		String outro = api.token(api.cadastrarEscritorio().email());
		String alheia = "/api/atividades/" + api.atividade(outro);

		assertThat(ids("")).isEmpty();
		assertThat(api.obter(proprietario, alheia)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.alterar(proprietario, alheia, "{\"titulo\": \"Invadida\"}")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.excluir(proprietario, alheia)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.obter(outro, alheia)).hasStatus(HttpStatus.OK);
	}

	@Test
	void cadaMudancaFicaNaAuditoria() {
		String id = campo(api.criarAtividade(proprietario, "Petição", null, null), "$.id");
		String atividade = "/api/atividades/" + id;
		api.alterar(proprietario, atividade, "{\"titulo\": \"Petição\", \"prioridade\": \"ALTA\"}");
		// Sem mudança: não gera registro.
		api.alterar(proprietario, atividade, "{\"titulo\": \"Petição\", \"prioridade\": \"ALTA\"}");
		api.excluir(proprietario, atividade);

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=ATIVIDADE&entidadeId=" + id, 3);

		assertThat(registros).extracting(registro -> registro.get("acao"))
				.containsExactly("ATIVIDADE_EXCLUIDA", "ATIVIDADE_ALTERADA", "ATIVIDADE_CRIADA");
		assertThat(registros.get(2).get("depois")).isEqualTo(Map.of("titulo", "Petição", "prioridade", "MEDIA"));
		assertThat(registros.get(1).get("antes")).isEqualTo(Map.of("prioridade", "MEDIA"));
		assertThat(registros.get(1).get("depois")).isEqualTo(Map.of("prioridade", "ALTA"));
		assertThat(registros.get(0).get("antes")).isEqualTo(Map.of("titulo", "Petição", "prioridade", "ALTA"));
	}

	// ---------------------------------------------------------------------- apoio

	private List<String> ids(String consulta) {
		MvcTestResult lista = api.obter(proprietario, "/api/atividades" + consulta);
		assertThat(lista).hasStatus(HttpStatus.OK);
		return JsonPath.read(corpo(lista), "$.content[*].id");
	}

	private static void assertProblema(MvcTestResult resposta, String tipo) {
		assertThat(resposta).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/" + tipo);
	}

}
