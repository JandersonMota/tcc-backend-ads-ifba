package br.com.juridora.financeiro;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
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
 * HU22 – honorários pela API, com PostgreSQL real e a aplicação conectada como {@code app_user}
 * (RLS valendo), e a recusa de excluir cliente ou processo com honorário.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class HonorariosIT {

	private static final String HONORARIOS = "/api/financeiro/honorarios";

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
	void registraComTodosOsDadosEDetalha() {
		UUID cliente = api.cliente(proprietario);
		UUID processo = processoCom(cliente);

		MvcTestResult registrado = api.postar(proprietario, HONORARIOS, """
				{"clienteId": "%s", "processoId": "%s", "tipo": "PARCELADO", "valor": 4500.5,
				 "descricao": "  Ação trabalhista: 3 parcelas "}""".formatted(cliente, processo));

		assertThat(registrado).hasStatus(HttpStatus.CREATED);
		String id = campo(registrado, "$.id");
		assertThat(registrado.getResponse().getHeader(HttpHeaders.LOCATION)).endsWith(HONORARIOS + "/" + id);
		assertThat(corpo(registrado)).contains("\"valor\":4500.50");
		assertThat(campo(registrado, "$.tipo")).isEqualTo("PARCELADO");
		assertThat(campo(registrado, "$.descricao")).isEqualTo("Ação trabalhista: 3 parcelas");
		assertThat(campo(registrado, "$.criadoPor")).isEqualTo(escritorio.usuarioId().toString());

		MvcTestResult detalhe = api.obter(proprietario, HONORARIOS + "/" + id);
		assertThat(detalhe).hasStatus(HttpStatus.OK);
		assertThat(campo(detalhe, "$.clienteId")).isEqualTo(cliente.toString());
		assertThat(campo(detalhe, "$.processoId")).isEqualTo(processo.toString());
		assertThat(corpo(detalhe)).contains("\"valor\":4500.50");
	}

	@Test
	void valorAceitaTexto() {
		UUID cliente = api.cliente(proprietario);
		MvcTestResult registrado = api.postar(proprietario, HONORARIOS, """
				{"clienteId": "%s", "processoId": "%s", "tipo": "FIXO", "valor": "800", "descricao": "Consulta"}"""
				.formatted(cliente, processoCom(cliente)));

		assertThat(registrado).hasStatus(HttpStatus.CREATED);
		assertThat(corpo(registrado)).contains("\"valor\":800.00");
	}

	@Test
	void dadosInvalidosRespondem400() {
		UUID cliente = api.cliente(proprietario);
		UUID processo = processoCom(cliente);

		assertThat(api.registrarHonorario(proprietario, null, processo, "100")).hasStatus(HttpStatus.BAD_REQUEST);
		MvcTestResult semProcesso = api.registrarHonorario(proprietario, cliente, null, "100");
		assertThat(semProcesso).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(campo(semProcesso, "$.campos[0].campo")).isEqualTo("processoId");
		assertThat(api.registrarHonorario(proprietario, cliente, processo, "0")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.registrarHonorario(proprietario, cliente, processo, "-10")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.registrarHonorario(proprietario, cliente, processo, "10.001"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.registrarHonorario(proprietario, cliente, processo, "10000000000000"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.registrarHonorario(proprietario, cliente, processo, "\"abc\""))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, HONORARIOS, """
				{"clienteId": "%s", "processoId": "%s", "tipo": "MENSAL", "valor": 1, "descricao": "D"}"""
				.formatted(cliente, processo))).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, HONORARIOS, """
				{"clienteId": "%s", "processoId": "%s", "tipo": "FIXO", "valor": 1, "descricao": "  "}"""
				.formatted(cliente, processo))).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, HONORARIOS, """
				{"clienteId": "%s", "processoId": "%s", "valor": 1, "descricao": "D"}"""
				.formatted(cliente, processo))).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(ids("")).isEmpty();
	}

	@Test
	void soClienteAtivoEProcessoNaoDesativadoComOClienteEntram() {
		UUID desativado = api.cliente(proprietario);
		api.acionar(proprietario, "/api/clientes/" + desativado + "/desativar");
		UUID cliente = api.cliente(proprietario);
		UUID processoDesativado = processoCom(cliente);
		api.acionar(proprietario, "/api/processos/" + processoDesativado + "/desativar");
		UUID suspenso = processoCom(cliente);
		api.acionar(proprietario, "/api/processos/" + suspenso + "/suspender");
		UUID semOCliente = api.processo(proprietario);
		String outro = api.token(api.cadastrarEscritorio().email());

		assertProblema(api.registrarHonorario(proprietario, desativado, semOCliente, "1"), "cliente-nao-vinculavel");
		assertProblema(api.registrarHonorario(proprietario, api.cliente(outro), semOCliente, "1"),
				"cliente-nao-vinculavel");
		assertProblema(api.registrarHonorario(proprietario, cliente, processoDesativado, "1"),
				"processo-nao-vinculavel");
		assertProblema(api.registrarHonorario(proprietario, cliente, api.processo(outro), "1"),
				"processo-nao-vinculavel");
		assertProblema(api.registrarHonorario(proprietario, cliente, semOCliente, "1"), "cliente-fora-do-processo");
		assertThat(api.registrarHonorario(proprietario, cliente, suspenso, "1")).hasStatus(HttpStatus.CREATED);
	}

	@Test
	void editaSubstituindoTudoEOVinculoAntigoContinuaMesmoDesativado() {
		UUID cliente = api.cliente(proprietario);
		UUID processo = processoCom(cliente);
		String honorario = HONORARIOS + "/"
				+ campo(api.registrarHonorario(proprietario, cliente, processo, "1500"), "$.id");
		api.acionar(proprietario, "/api/clientes/" + cliente + "/desativar");
		api.acionar(proprietario, "/api/processos/" + processo + "/desativar");

		MvcTestResult mantido = api.alterar(proprietario, honorario, """
				{"clienteId": "%s", "processoId": "%s", "tipo": "POR_ETAPA", "valor": 2000,
				 "descricao": "Inicial e sentença"}""".formatted(cliente, processo));
		assertThat(mantido).hasStatus(HttpStatus.OK);
		assertThat(campo(mantido, "$.tipo")).isEqualTo("POR_ETAPA");
		assertThat(corpo(mantido)).contains("\"valor\":2000.00");

		// Troca de cliente e processo: os novos são conferidos.
		UUID clienteAtivo = api.cliente(proprietario);
		UUID outroProcesso = processoCom(clienteAtivo);
		MvcTestResult trocado = api.alterar(proprietario, honorario, """
				{"clienteId": "%s", "processoId": "%s", "tipo": "POR_ETAPA", "valor": 2000,
				 "descricao": "Inicial e sentença"}""".formatted(clienteAtivo, outroProcesso));
		assertThat(trocado).hasStatus(HttpStatus.OK);
		assertThat(campo(trocado, "$.processoId")).isEqualTo(outroProcesso.toString());
		// Fora do honorário, o processo desativado não volta.
		assertProblema(api.alterar(proprietario, honorario, """
				{"clienteId": "%s", "processoId": "%s", "tipo": "FIXO", "valor": 1, "descricao": "D"}"""
				.formatted(clienteAtivo, processo)), "processo-nao-vinculavel");
		// E o processo não sai.
		assertThat(api.alterar(proprietario, honorario, """
				{"clienteId": "%s", "tipo": "FIXO", "valor": 1, "descricao": "D"}""".formatted(clienteAtivo)))
				.hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void listaDoMaisRecenteEFiltraPorClienteProcessoETipo() {
		UUID cliente = api.cliente(proprietario);
		UUID outroCliente = api.cliente(proprietario);
		UUID processo = processoCom(cliente);
		String primeiro = campo(api.registrarHonorario(proprietario, cliente, processoCom(cliente), "300"), "$.id");
		String segundo = campo(api.registrarHonorario(proprietario, cliente, processo, "100"), "$.id");
		String terceiro = campo(api.postar(proprietario, HONORARIOS, """
				{"clienteId": "%s", "processoId": "%s", "tipo": "PARCELADO", "valor": 200, "descricao": "Parcelado"}"""
				.formatted(outroCliente, processoCom(outroCliente))), "$.id");

		assertThat(ids("")).containsExactly(terceiro, segundo, primeiro);
		assertThat(ids("?clienteId=" + cliente)).containsExactly(segundo, primeiro);
		assertThat(ids("?processoId=" + processo)).containsExactly(segundo);
		assertThat(ids("?tipo=PARCELADO")).containsExactly(terceiro);
		assertThat(ids("?sort=valor,asc")).containsExactly(segundo, terceiro, primeiro);
		assertThat(api.obter(proprietario, HONORARIOS + "?tipo=MENSAL")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void clienteEProcessoComHonorarioNaoSaoExcluidos() {
		UUID cliente = api.cliente(proprietario);
		UUID processo = processoCom(cliente);
		String honorario = HONORARIOS + "/"
				+ campo(api.registrarHonorario(proprietario, cliente, processo, "100"), "$.id");
		// Fora do processo (HU15), o cliente não esbarra mais na RN13, mas o honorário o segura.
		assertThat(api.definirClientes(proprietario, processo)).hasStatus(HttpStatus.OK);

		assertProblema(api.excluir(proprietario, "/api/clientes/" + cliente), "cliente-com-honorarios");
		assertProblema(api.excluir(proprietario, "/api/processos/" + processo), "processo-com-honorarios");

		// Sem o honorário, saem normalmente.
		assertThat(api.excluir(proprietario, honorario)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.excluir(proprietario, "/api/clientes/" + cliente)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.excluir(proprietario, "/api/processos/" + processo)).hasStatus(HttpStatus.NO_CONTENT);
	}

	@Test
	void excluiDeVez() {
		String honorario = HONORARIOS + "/" + api.honorario(proprietario);

		assertThat(api.excluir(proprietario, honorario)).hasStatus(HttpStatus.NO_CONTENT);
		MvcTestResult depois = api.obter(proprietario, honorario);
		assertThat(depois).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(depois, "$.type")).isEqualTo("/problemas/honorario-nao-encontrado");
	}

	@Test
	void honorarioDeOutroEscritorioNaoApareceEResponde404() {
		String outro = api.token(api.cadastrarEscritorio().email());
		String alheio = HONORARIOS + "/" + api.honorario(outro);
		UUID cliente = api.cliente(proprietario);

		assertThat(ids("")).isEmpty();
		assertThat(api.obter(proprietario, alheio)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.alterar(proprietario, alheio, """
				{"clienteId": "%s", "processoId": "%s", "tipo": "FIXO", "valor": 1, "descricao": "Invadido"}"""
				.formatted(cliente, processoCom(cliente)))).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.excluir(proprietario, alheio)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(api.obter(outro, alheio), "$.descricao")).isEqualTo("Honorário");
	}

	@Test
	void cadaMudancaFicaNaAuditoria() {
		UUID cliente = api.cliente(proprietario);
		UUID processo = processoCom(cliente);
		String id = campo(api.registrarHonorario(proprietario, cliente, processo, "1500"), "$.id");
		String honorario = HONORARIOS + "/" + id;
		String alteracao = """
				{"clienteId": "%s", "processoId": "%s", "tipo": "FIXO", "valor": 1750.00, "descricao": "Honorário"}"""
				.formatted(cliente, processo);
		api.alterar(proprietario, honorario, alteracao);
		// Sem mudança: não gera registro.
		api.alterar(proprietario, honorario, alteracao.replace("1750.00", "1750"));
		api.excluir(proprietario, honorario);

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=HONORARIO&entidadeId=" + id, 3);

		assertThat(registros).extracting(registro -> registro.get("acao"))
				.containsExactly("HONORARIO_EXCLUIDO", "HONORARIO_ALTERADO", "HONORARIO_REGISTRADO");
		assertThat(registros.get(2).get("depois")).isEqualTo(Map.of("clienteId", cliente.toString(),
				"processoId", processo.toString(), "tipo", "FIXO", "valor", "1500.00", "descricao", "Honorário"));
		assertThat(registros.get(1).get("antes")).isEqualTo(Map.of("valor", "1500.00"));
		assertThat(registros.get(1).get("depois")).isEqualTo(Map.of("valor", "1750.00"));
		assertThat(registros.get(0).get("antes")).isEqualTo(Map.of("clienteId", cliente.toString(),
				"processoId", processo.toString(), "tipo", "FIXO", "valor", "1750.00", "descricao", "Honorário"));
	}

	// ---------------------------------------------------------------------- apoio

	private UUID processoCom(UUID cliente) {
		return api.processoCom(proprietario, cliente);
	}

	private List<String> ids(String consulta) {
		MvcTestResult lista = api.obter(proprietario, HONORARIOS + consulta);
		assertThat(lista).hasStatus(HttpStatus.OK);
		return JsonPath.read(corpo(lista), "$.content[*].id");
	}

	private static void assertProblema(MvcTestResult resposta, String tipo) {
		assertThat(resposta).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/" + tipo);
	}

}
