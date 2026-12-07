package br.com.juridora.processo;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static br.com.juridora.ApoioApi.cpf;
import static br.com.juridora.ApoioApi.numeroCnj;
import static org.assertj.core.api.Assertions.assertThat;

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
 * HU14 – processos pela API, com PostgreSQL real e a aplicação conectada como {@code app_user}
 * (RLS valendo). O limite de processos do plano (RN09) é reduzido a 3 aqui, para testar o
 * bloqueio sem cadastrar 50.
 */
@SpringBootTest(properties = "juridora.planos.free.processos=3")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ProcessosIT {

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

	// ------------------------------------------------------------------ cadastro

	@Test
	void cadastraProcessoAtivoComTribunalDerivadoDoNumero() {
		String numero = numeroCnj();
		MvcTestResult resposta = api.postar(proprietario, "/api/processos", """
				{"numeroCnj": "%s", "comarca": " Salvador ", "vara": "1ª Vara Cível",
				 "classe": "Procedimento Comum Cível", "assunto": "Dano Moral", "valorCausa": 15000.5,
				 "dataDistribuicao": "2025-03-10"}""".formatted(numero.replaceAll("[.-]", "")));

		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		String id = campo(resposta, "$.id");
		assertThat(resposta.getResponse().getHeader(HttpHeaders.LOCATION)).isEqualTo("/api/processos/" + id);
		assertThat(campo(resposta, "$.numeroCnj")).isEqualTo(numero);
		assertThat(campo(resposta, "$.tribunal")).isEqualTo("TJBA");
		assertThat(campo(resposta, "$.comarca")).isEqualTo("Salvador");
		assertThat(campo(resposta, "$.valorCausa")).isEqualTo("15000.5");
		assertThat(campo(resposta, "$.dataDistribuicao")).isEqualTo("2025-03-10");
		assertThat(campo(resposta, "$.status")).isEqualTo("ATIVO");
		assertThat(campo(resposta, "$.cadastradoEm")).isNotEqualTo("null");

		MvcTestResult buscado = api.obter(proprietario, "/api/processos/" + id);
		assertThat(buscado).hasStatus(HttpStatus.OK);
		assertThat(campo(buscado, "$.vara")).isEqualTo("1ª Vara Cível");
		assertThat(campo(buscado, "$.valorCausa")).isEqualTo("15000.5");
	}

	@Test
	void cadastraSoComONumero() {
		MvcTestResult resposta = api.cadastrarProcesso(proprietario, numeroCnj("5", "05"));

		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		assertThat(campo(resposta, "$.tribunal")).isEqualTo("TRT5");
		assertThat(campo(resposta, "$.comarca")).isEqualTo("null");
		assertThat(campo(resposta, "$.valorCausa")).isEqualTo("null");
	}

	@Test
	void dadosInvalidosRespondem400() {
		List<String> corpos = List.of(
				"""
				{"numeroCnj": "0001234-56.2026.8.05.0001"}""",
				"""
				{"numeroCnj": "0001234-91.2026.8.05"}""",
				"""
				{"numeroCnj": "%s"}""".formatted(numeroCnj("8", "28")),
				"""
				{}""",
				"""
				{"numeroCnj": "%s", "valorCausa": -1}""".formatted(numeroCnj()),
				"""
				{"numeroCnj": "%s", "valorCausa": 10.123}""".formatted(numeroCnj()),
				"""
				{"numeroCnj": "%s", "dataDistribuicao": "2999-01-01"}""".formatted(numeroCnj()),
				"""
				{"numeroCnj": "%s", "dataDistribuicao": "2024-12-31"}""".formatted(numeroCnj()),
				"""
				{"numeroCnj": "%s", "dataDistribuicao": "10/03/2025"}""".formatted(numeroCnj()));

		assertThat(corpos).allSatisfy(json -> assertThat(api.postar(proprietario, "/api/processos", json))
				.as(json).hasStatus(HttpStatus.BAD_REQUEST));
		assertThat(ids("")).isEmpty();
	}

	@Test
	void numeroRepetidoNoEscritorioResponde409EEmOutroEscritorioEPermitido() {
		String numero = numeroCnj();
		assertThat(api.cadastrarProcesso(proprietario, numero)).hasStatus(HttpStatus.CREATED);

		MvcTestResult repetido = api.cadastrarProcesso(proprietario, numero.replaceAll("[.-]", ""));
		assertThat(repetido).hasStatus(HttpStatus.CONFLICT);
		assertThat(campo(repetido, "$.type")).isEqualTo("/problemas/numero-cnj-ja-cadastrado");

		String outro = api.token(api.cadastrarEscritorio().email());
		assertThat(api.cadastrarProcesso(outro, numero)).hasStatus(HttpStatus.CREATED);
	}

	@Test
	void tenantIdEnviadoNoCorpoEIgnorado() {
		Cadastro outroEscritorio = api.cadastrarEscritorio();
		String outro = api.token(outroEscritorio.email());

		MvcTestResult resposta = api.postar(proprietario, "/api/processos", """
				{"numeroCnj": "%s", "tenantId": "%s"}""".formatted(numeroCnj(), outroEscritorio.escritorioId()));

		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		String processo = "/api/processos/" + campo(resposta, "$.id");
		assertThat(api.obter(proprietario, processo)).hasStatus(HttpStatus.OK);
		assertThat(api.obter(outro, processo)).hasStatus(HttpStatus.NOT_FOUND);
	}

	// ------------------------------------------------------------------ consulta

	@Test
	void listaDoMaisRecenteComBuscaEFiltroDeStatus() {
		String numeroCivel = numeroCnj();
		UUID civel = UUID.fromString(campo(api.postar(proprietario, "/api/processos", """
				{"numeroCnj": "%s", "classe": "Procedimento Comum Cível"}""".formatted(numeroCivel)), "$.id"));
		UUID trabalhista = UUID.fromString(campo(api.postar(proprietario, "/api/processos", """
				{"numeroCnj": "%s", "assunto": "Horas Extras"}""".formatted(numeroCnj("5", "05"))), "$.id"));
		api.acionar(proprietario, "/api/processos/" + civel + "/desativar");

		assertThat(ids("")).containsExactly(trabalhista.toString(), civel.toString());
		assertThat(ids("status=DESATIVADO")).containsExactly(civel.toString());
		assertThat(ids("status=ATIVO")).containsExactly(trabalhista.toString());
		assertThat(ids("busca=horas")).containsExactly(trabalhista.toString());
		assertThat(ids("busca=COMUM")).containsExactly(civel.toString());
		assertThat(ids("busca=" + numeroCivel.substring(0, 10))).containsExactly(civel.toString());
		assertThat(ids("busca=" + numeroCivel.replaceAll("[.-]", "").substring(2, 12))).containsExactly(
				civel.toString());
		assertThat(ids("busca=%25")).isEmpty();
		assertThat(ids("sort=tribunal,desc")).containsExactly(trabalhista.toString(), civel.toString());
		assertThat(api.obter(proprietario, "/api/processos?status=QUALQUER")).hasStatus(HttpStatus.BAD_REQUEST);

		MvcTestResult pagina = api.obter(proprietario, "/api/processos?size=1&page=1");
		assertThat(campo(pagina, "$.page.totalElements")).isEqualTo("2");
		assertThat(campo(pagina, "$.content[0].id")).isEqualTo(civel.toString());
	}

	@Test
	void listaTrazOsClientesEBuscaPeloNomeDeles() {
		UUID joao = UUID.fromString(campo(api.cadastrarCliente(proprietario, "João da Silva", cpf()), "$.id"));
		UUID maria = UUID.fromString(campo(api.cadastrarCliente(proprietario, "Maria Souza", cpf()), "$.id"));
		UUID doJoao = api.processo(proprietario);
		UUID dosDois = api.processo(proprietario);
		UUID semCliente = api.processo(proprietario);
		api.definirClientes(proprietario, doJoao, joao);
		api.definirClientes(proprietario, dosDois, maria, joao);
		api.acionar(proprietario, "/api/clientes/" + joao + "/desativar");
		// Outro escritório com cliente do mesmo nome: a busca não passa para lá (RN02).
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID joaoDoOutro = UUID.fromString(campo(api.cadastrarCliente(outro, "João da Silva", cpf()), "$.id"));
		api.definirClientes(outro, api.processo(outro), joaoDoOutro);

		MvcTestResult lista = api.obter(proprietario, "/api/processos");
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(lista), "$.content[?(@.id=='%s')].clientes[*].nome"
				.formatted(dosDois))).containsExactly("João da Silva", "Maria Souza");
		assertThat(JsonPath.<List<Object>>read(ApoioApi.corpo(lista), "$.content[?(@.id=='%s')].clientes[*]"
				.formatted(semCliente))).isEmpty();
		assertThat(campo(api.obter(proprietario, "/api/processos/" + doJoao), "$.clientes[0].id"))
				.isEqualTo(joao.toString());

		assertThat(ids("busca=joão da")).containsExactlyInAnyOrder(doJoao.toString(), dosDois.toString());
		assertThat(ids("busca=SOUZA")).containsExactly(dosDois.toString());
		assertThat(ids("busca=ninguém")).isEmpty();
		assertThat(campo(api.obter(proprietario, "/api/clientes/" + maria + "/processos?busca=joão"),
				"$.content[0].id")).isEqualTo(dosDois.toString());
	}

	@Test
	void processosDeOutroEscritorioNaoAparecemERespondem404() {
		String outro = api.token(api.cadastrarEscritorio().email());
		String processo = "/api/processos/" + api.processo(outro);

		List<MvcTestResult> respostas = List.of(
				api.obter(proprietario, processo),
				api.alterar(proprietario, processo, """
						{"numeroCnj": "%s", "comarca": "Invadida"}""".formatted(numeroCnj())),
				api.acionar(proprietario, processo + "/suspender"),
				api.acionar(proprietario, processo + "/desativar"),
				api.acionar(proprietario, processo + "/reativar"),
				api.excluir(proprietario, processo));

		assertThat(respostas).allSatisfy(resposta -> {
			assertThat(resposta).hasStatus(HttpStatus.NOT_FOUND);
			assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/processo-nao-encontrado");
		});
		assertThat(ids("")).isEmpty();
		assertThat(campo(api.obter(outro, processo), "$.comarca")).isEqualTo("null");
		assertThat(campo(api.obter(outro, processo), "$.status")).isEqualTo("ATIVO");
	}

	// -------------------------------------------------------------------- edição

	@Test
	void editaOsDadosInteirosInclusiveONumeroEmQualquerStatus() {
		String processo = "/api/processos/" + api.processo(proprietario);
		api.acionar(proprietario, processo + "/suspender");
		String novoNumero = numeroCnj("4", "01");

		MvcTestResult resposta = api.alterar(proprietario, processo, """
				{"numeroCnj": "%s", "vara": "3ª Vara Federal"}""".formatted(novoNumero));

		assertThat(resposta).hasStatus(HttpStatus.OK);
		assertThat(campo(resposta, "$.numeroCnj")).isEqualTo(novoNumero);
		assertThat(campo(resposta, "$.tribunal")).isEqualTo("TRF1");
		assertThat(campo(resposta, "$.vara")).isEqualTo("3ª Vara Federal");
		assertThat(campo(resposta, "$.status")).isEqualTo("SUSPENSO");
	}

	@Test
	void editarParaONumeroDeOutroProcessoResponde409() {
		String numero = numeroCnj();
		api.cadastrarProcesso(proprietario, numero);
		String outro = "/api/processos/" + api.processo(proprietario);

		MvcTestResult resposta = api.alterar(proprietario, outro, """
				{"numeroCnj": "%s"}""".formatted(numero));

		assertThat(resposta).hasStatus(HttpStatus.CONFLICT);
		assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/numero-cnj-ja-cadastrado");
	}

	@Test
	void suspendeDesativaEReativa() {
		String processo = "/api/processos/" + api.processo(proprietario);

		assertThat(api.acionar(proprietario, processo + "/suspender")).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(campo(api.obter(proprietario, processo), "$.status")).isEqualTo("SUSPENSO");
		assertThat(api.acionar(proprietario, processo + "/desativar")).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.acionar(proprietario, processo + "/desativar")).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(campo(api.obter(proprietario, processo), "$.status")).isEqualTo("DESATIVADO");
		assertThat(api.acionar(proprietario, processo + "/reativar")).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(campo(api.obter(proprietario, processo), "$.status")).isEqualTo("ATIVO");
	}

	// ----------------------------------------------------------- limite do plano

	@Test
	void limiteDoPlanoContaTodosOsStatusESoAExclusaoLiberaVaga() {
		UUID primeiro = api.processo(proprietario);
		UUID segundo = api.processo(proprietario);
		api.processo(proprietario);

		MvcTestResult alemDoLimite = api.cadastrarProcesso(proprietario, numeroCnj());
		assertThat(alemDoLimite).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(alemDoLimite, "$.type")).isEqualTo("/problemas/limite-do-plano");
		assertThat(campo(alemDoLimite, "$.detail")).isEqualTo("O plano do escritório permite até 3 processos."
				+ " Para cadastrar outro processo, exclua um processo para liberar espaço.");

		// Desativado continua contando: não libera vaga.
		api.acionar(proprietario, "/api/processos/" + primeiro + "/desativar");
		assertThat(api.cadastrarProcesso(proprietario, numeroCnj())).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		// Mudar o status, ler e editar continuam liberados no limite.
		assertThat(api.acionar(proprietario, "/api/processos/" + primeiro + "/reativar"))
				.hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.alterar(proprietario, "/api/processos/" + primeiro, """
				{"numeroCnj": "%s", "comarca": "Salvador"}""".formatted(numeroCnj()))).hasStatus(HttpStatus.OK);

		// Só a exclusão libera vaga.
		assertThat(api.excluir(proprietario, "/api/processos/" + segundo)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.cadastrarProcesso(proprietario, numeroCnj())).hasStatus(HttpStatus.CREATED);
	}

	// ------------------------------------------------------------------ exclusão

	@Test
	void excluiOProcessoDeVezELiberaONumero() {
		String numero = numeroCnj();
		String processo = "/api/processos/" + campo(api.cadastrarProcesso(proprietario, numero), "$.id");
		api.acionar(proprietario, processo + "/desativar");

		assertThat(api.excluir(proprietario, processo)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.obter(proprietario, processo)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.excluir(proprietario, processo)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.cadastrarProcesso(proprietario, numero)).hasStatus(HttpStatus.CREATED);
	}

	// ----------------------------------------------------------------- auditoria

	@Test
	void cadaOperacaoFicaNaAuditoriaComAntesEDepois() {
		String numero = numeroCnj();
		MvcTestResult cadastro = api.postar(proprietario, "/api/processos", """
				{"numeroCnj": "%s", "comarca": "Salvador", "valorCausa": 1500}""".formatted(numero));
		String id = campo(cadastro, "$.id");
		String processo = "/api/processos/" + id;
		api.alterar(proprietario, processo, """
				{"numeroCnj": "%s", "comarca": "Feira de Santana", "valorCausa": 1500}""".formatted(numero));
		// Mesmos dados: não gera registro.
		api.alterar(proprietario, processo, """
				{"numeroCnj": "%s", "comarca": " Feira de Santana ", "valorCausa": 1500.00}"""
				.formatted(numero.replaceAll("[.-]", "")));
		api.acionar(proprietario, processo + "/desativar");
		api.acionar(proprietario, processo + "/desativar");
		api.excluir(proprietario, processo);

		List<Map<String, Object>> registros =
				api.registrosDeAuditoria(proprietario, "entidade=PROCESSO&entidadeId=" + id, 4);

		assertThat(registros).extracting(registro -> registro.get("acao")).containsExactly("PROCESSO_EXCLUIDO",
				"PROCESSO_STATUS_ALTERADO", "PROCESSO_ALTERADO", "PROCESSO_CADASTRADO");
		assertThat(registros).allSatisfy(registro ->
				assertThat(registro.get("usuarioId")).isEqualTo(escritorio.usuarioId().toString()));
		assertThat(registros.get(3).get("depois")).isEqualTo(Map.of("numeroCnj", numero, "tribunal", "TJBA",
				"comarca", "Salvador", "valorCausa", "1500.00", "status", "ATIVO"));
		assertThat(registros.get(2).get("antes")).isEqualTo(Map.of("comarca", "Salvador"));
		assertThat(registros.get(2).get("depois")).isEqualTo(Map.of("comarca", "Feira de Santana"));
		assertThat(registros.get(1).get("antes")).isEqualTo(Map.of("status", "ATIVO"));
		assertThat(registros.get(1).get("depois")).isEqualTo(Map.of("status", "DESATIVADO"));
		assertThat(registros.get(0).get("antes")).isEqualTo(Map.of("numeroCnj", numero));
		assertThat(registros.get(0).get("depois")).isEqualTo(Map.of());
	}

	// ------------------------------------------------------------------ apoio

	private List<String> ids(String consulta) {
		MvcTestResult resposta = api.obter(proprietario, "/api/processos" + (consulta.isEmpty() ? "" : "?" + consulta));
		assertThat(resposta).hasStatus(HttpStatus.OK);
		return JsonPath.read(corpo(resposta), "$.content[*].id");
	}

}
