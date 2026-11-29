package br.com.juridora.processo;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static br.com.juridora.ApoioApi.cpf;
import static br.com.juridora.ApoioApi.emailUnico;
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
 * HU15 – clientes, advogados responsáveis e partes do processo pela API, com PostgreSQL real e a
 * aplicação conectada como {@code app_user} (RLS valendo), e a RN13 na exclusão de cliente.
 */
@SpringBootTest(properties = "juridora.planos.free.usuarios-ativos=10")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class EnvolvidosIT {

	private static final String CPF_ANA = "52998224725";

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	Cadastro escritorio;

	String proprietario;

	UUID processo;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		escritorio = api.cadastrarEscritorio();
		proprietario = api.token(escritorio.email());
		processo = api.processo(proprietario);
	}

	// ------------------------------------------------------------------- clientes

	@Test
	void processoComDoisClientesEPartesNosDoisPolos() {
		UUID zelia = cliente("Zélia");
		UUID bruno = cliente("Bruno");
		api.adicionarParte(proprietario, processo, "Réu S.A.", "PASSIVO");
		api.adicionarParte(proprietario, processo, "Bruno", "ATIVO");

		MvcTestResult vinculados = api.definirClientes(proprietario, processo, zelia, bruno, zelia);

		assertThat(vinculados).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<String>>read(corpo(vinculados), "$[*].nome")).containsExactly("Bruno", "Zélia");
		MvcTestResult envolvidos = api.obter(proprietario, envolvidos());
		assertThat(envolvidos).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<String>>read(corpo(envolvidos), "$.clientes[*].id"))
				.containsExactly(bruno.toString(), zelia.toString());
		assertThat(JsonPath.<List<Boolean>>read(corpo(envolvidos), "$.clientes[*].ativo")).containsOnly(true);
		assertThat(JsonPath.<List<String>>read(corpo(envolvidos), "$.partes[*].polo"))
				.containsExactly("ATIVO", "PASSIVO");
		assertThat(JsonPath.<List<String>>read(corpo(envolvidos), "$.advogados")).isEmpty();

		// Lista vazia desvincula todos: o cliente não é obrigatório.
		assertThat(api.definirClientes(proprietario, processo)).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario, envolvidos())), "$.clientes")).isEmpty();
	}

	@Test
	void clienteDesativadoOuDeOutroEscritorioNaoEntraMasOVinculoAntigoContinua() {
		UUID ana = cliente("Ana");
		UUID desativado = cliente("Desativado");
		api.acionar(proprietario, "/api/clientes/" + desativado + "/desativar");
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID deOutroEscritorio = api.cliente(outro);

		MvcTestResult comDesativado = api.definirClientes(proprietario, processo, ana, desativado);
		assertThat(comDesativado).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(comDesativado, "$.type")).isEqualTo("/problemas/cliente-nao-vinculavel");
		MvcTestResult comOutro = api.definirClientes(proprietario, processo, deOutroEscritorio);
		assertThat(comOutro).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(comOutro, "$.type")).isEqualTo("/problemas/cliente-nao-vinculavel");
		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario, envolvidos())), "$.clientes")).isEmpty();

		assertThat(api.definirClientes(proprietario, processo, ana)).hasStatus(HttpStatus.OK);
		api.acionar(proprietario, "/api/clientes/" + ana + "/desativar");

		// Já vinculado: continua, aparece desativado e pode ser mantido na lista.
		MvcTestResult mantido = api.definirClientes(proprietario, processo, ana);
		assertThat(mantido).hasStatus(HttpStatus.OK);
		assertThat(campo(mantido, "$[0].ativo")).isEqualTo("false");
	}

	@Test
	void listaAusenteOuComIdInvalidoResponde400() {
		String rota = "/api/processos/" + processo + "/clientes";

		assertThat(api.alterar(proprietario, rota, "{}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.alterar(proprietario, rota, "{\"clienteIds\": [null]}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.alterar(proprietario, rota, "{\"clienteIds\": [\"abc\"]}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.alterar(proprietario, "/api/processos/" + processo + "/advogados", "{}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
	}

	// ------------------------------------------------------------------ advogados

	@Test
	void advogadosSaoUsuariosAtivosDoEscritorio() {
		UUID helena = api.membro(proprietario, emailUnico(), "Advogado");
		UUID estagiario = api.membro(proprietario, emailUnico(), "Estagiário");
		UUID saiu = api.membro(proprietario, emailUnico(), "Usuário");
		api.acionar(proprietario, "/api/usuarios/" + saiu + "/desativar");
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID deOutroEscritorio = api.membro(outro, emailUnico(), "Advogado");

		MvcTestResult definidos = api.definirAdvogados(proprietario, processo, helena, estagiario,
				escritorio.usuarioId());
		assertThat(definidos).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<String>>read(corpo(definidos), "$[*].id")).containsExactlyInAnyOrder(
				helena.toString(), estagiario.toString(), escritorio.usuarioId().toString());
		assertThat(JsonPath.<List<String>>read(corpo(definidos), "$[*].email")).doesNotContainNull();

		for (UUID recusado : List.of(saiu, deOutroEscritorio, UUID.randomUUID())) {
			MvcTestResult resposta = api.definirAdvogados(proprietario, processo, helena, recusado);
			assertThat(resposta).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
			assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/advogado-nao-vinculavel");
		}

		// Responsável desativado depois continua no processo.
		api.acionar(proprietario, "/api/usuarios/" + helena + "/desativar");
		MvcTestResult envolvidos = api.obter(proprietario, envolvidos());
		assertThat(JsonPath.<List<Boolean>>read(corpo(envolvidos), "$.advogados[?(@.id == '" + helena + "')].ativo"))
				.containsExactly(false);
	}

	// --------------------------------------------------------------------- partes

	@Test
	void cadastraEditaERemovePartes() {
		String partes = "/api/processos/" + processo + "/partes";
		MvcTestResult nova = api.postar(proprietario, partes, """
				{"nome": " Ana Souza ", "tipoPessoa": "PF", "documento": "529.982.247-25", "polo": "ATIVO"}""");

		assertThat(nova).hasStatus(HttpStatus.CREATED);
		String parte = partes + "/" + campo(nova, "$.id");
		assertThat(nova.getResponse().getHeader(HttpHeaders.LOCATION)).isEqualTo(parte);
		assertThat(campo(nova, "$.nome")).isEqualTo("Ana Souza");
		assertThat(campo(nova, "$.documento")).isEqualTo(CPF_ANA);

		MvcTestResult empresa = api.postar(proprietario, partes, """
				{"nome": "Empresa", "tipoPessoa": "PJ", "documento": "12.ABC.345/01DE-35", "polo": "PASSIVO"}""");
		assertThat(empresa).hasStatus(HttpStatus.CREATED);
		assertThat(campo(empresa, "$.documento")).isEqualTo("12ABC34501DE35");

		MvcTestResult editada = api.alterar(proprietario, parte, """
				{"nome": "Ana Souza", "tipoPessoa": "PF", "polo": "TERCEIRO"}""");
		assertThat(editada).hasStatus(HttpStatus.OK);
		assertThat(campo(editada, "$.polo")).isEqualTo("TERCEIRO");
		assertThat(campo(editada, "$.documento")).isEqualTo("null");

		MvcTestResult lista = api.obter(proprietario, partes);
		assertThat(lista).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<String>>read(corpo(lista), "$[*].nome")).containsExactly("Empresa", "Ana Souza");

		assertThat(api.excluir(proprietario, parte)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.excluir(proprietario, parte)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(api.alterar(proprietario, parte, """
				{"nome": "Ana", "tipoPessoa": "PF", "polo": "ATIVO"}"""), "$.type"))
				.isEqualTo("/problemas/parte-nao-encontrada");
		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario, partes)), "$[*].nome"))
				.containsExactly("Empresa");
	}

	@Test
	void parteInvalidaResponde400EDocumentoRepetidoNoProcessoResponde409() {
		String partes = "/api/processos/" + processo + "/partes";
		List<String> invalidas = List.of(
				"""
				{"tipoPessoa": "PF", "polo": "ATIVO"}""",
				"""
				{"nome": "Ana", "polo": "ATIVO"}""",
				"""
				{"nome": "Ana", "tipoPessoa": "PF"}""",
				"""
				{"nome": "Ana", "tipoPessoa": "PF", "polo": "AUTOR"}""",
				"""
				{"nome": "Ana", "tipoPessoa": "PF", "documento": "529.982.247-24", "polo": "ATIVO"}""",
				"""
				{"nome": "Ana", "tipoPessoa": "PJ", "documento": "%s", "polo": "ATIVO"}""".formatted(CPF_ANA));
		assertThat(invalidas).allSatisfy(json -> assertThat(api.postar(proprietario, partes, json)).as(json)
				.hasStatus(HttpStatus.BAD_REQUEST));

		String ana = """
				{"nome": "Ana", "tipoPessoa": "PF", "documento": "%s", "polo": "ATIVO"}""".formatted(CPF_ANA);
		assertThat(api.postar(proprietario, partes, ana)).hasStatus(HttpStatus.CREATED);
		MvcTestResult repetida = api.postar(proprietario, partes, ana);
		assertThat(repetida).hasStatus(HttpStatus.CONFLICT);
		assertThat(campo(repetida, "$.type")).isEqualTo("/problemas/documento-da-parte-repetido");
		// Em outro processo, o mesmo documento é permitido.
		assertThat(api.postar(proprietario, "/api/processos/" + api.processo(proprietario) + "/partes", ana))
				.hasStatus(HttpStatus.CREATED);
	}

	@Test
	void parteDeOutroProcessoResponde404() {
		UUID outroProcesso = api.processo(proprietario);
		UUID parteDoOutro = api.parte(proprietario, outroProcesso);
		String rota = "/api/processos/" + processo + "/partes/" + parteDoOutro;

		assertThat(api.alterar(proprietario, rota, """
				{"nome": "Movida", "tipoPessoa": "PF", "polo": "ATIVO"}""")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.excluir(proprietario, rota)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(api.obter(proprietario, "/api/processos/" + outroProcesso + "/partes"), "$[0].nome"))
				.isEqualTo("Parte");
	}

	// ---------------------------------------------------------------------- RN13

	@Test
	void clienteVinculadoAProcessoNaoPodeSerExcluidoMasPodeSerDesativado() {
		UUID ana = cliente("Ana");
		api.definirClientes(proprietario, processo, ana);
		String cliente = "/api/clientes/" + ana;

		MvcTestResult exclusao = api.excluir(proprietario, cliente);
		assertThat(exclusao).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(exclusao, "$.type")).isEqualTo("/problemas/cliente-vinculado-a-processo");
		assertThat(api.acionar(proprietario, cliente + "/desativar")).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.obter(proprietario, cliente)).hasStatus(HttpStatus.OK);

		// Vale para processo em qualquer status; sem vínculo, a exclusão volta a valer.
		api.acionar(proprietario, "/api/processos/" + processo + "/desativar");
		assertThat(api.excluir(proprietario, cliente)).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		api.definirClientes(proprietario, processo);
		assertThat(api.excluir(proprietario, cliente)).hasStatus(HttpStatus.NO_CONTENT);
	}

	@Test
	void excluirOProcessoLevaOsVinculosEAsPartes() {
		UUID ana = cliente("Ana");
		api.definirClientes(proprietario, processo, ana);
		api.definirAdvogados(proprietario, processo, escritorio.usuarioId());
		api.parte(proprietario, processo);

		assertThat(api.excluir(proprietario, "/api/processos/" + processo)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.obter(proprietario, envolvidos())).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.excluir(proprietario, "/api/clientes/" + ana)).hasStatus(HttpStatus.NO_CONTENT);
	}

	// --------------------------------------------------------------- isolamento

	@Test
	void processoDeOutroEscritorioResponde404EmTodaRota() {
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID processoDoOutro = api.processo(outro);
		UUID parteDoOutro = api.parte(outro, processoDoOutro);
		String base = "/api/processos/" + processoDoOutro;

		List<MvcTestResult> respostas = List.of(
				api.obter(proprietario, base + "/envolvidos"),
				api.definirClientes(proprietario, processoDoOutro),
				api.definirAdvogados(proprietario, processoDoOutro),
				api.obter(proprietario, base + "/partes"),
				api.adicionarParte(proprietario, processoDoOutro, "Invasora", "ATIVO"),
				api.alterar(proprietario, base + "/partes/" + parteDoOutro, """
						{"nome": "Invadida", "tipoPessoa": "PF", "polo": "ATIVO"}"""),
				api.excluir(proprietario, base + "/partes/" + parteDoOutro));

		assertThat(respostas).allSatisfy(resposta -> {
			assertThat(resposta).hasStatus(HttpStatus.NOT_FOUND);
			assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/processo-nao-encontrado");
		});
		assertThat(JsonPath.<List<String>>read(corpo(api.obter(outro, base + "/partes")), "$[*].nome"))
				.containsExactly("Parte");
	}

	// ----------------------------------------------------------------- auditoria

	@Test
	void cadaMudancaFicaNaAuditoriaDoProcesso() {
		UUID ana = cliente("Ana");
		api.definirClientes(proprietario, processo, ana);
		// Mesmo conjunto: não gera registro.
		api.definirClientes(proprietario, processo, ana);
		api.definirAdvogados(proprietario, processo, escritorio.usuarioId());
		String parte = "/api/processos/" + processo + "/partes/" + campo(api.postar(proprietario,
				"/api/processos/" + processo + "/partes", """
						{"nome": "Ré", "tipoPessoa": "PF", "documento": "%s", "polo": "PASSIVO"}"""
						.formatted(CPF_ANA)), "$.id");
		String parteId = parte.substring(parte.lastIndexOf('/') + 1);
		api.alterar(proprietario, parte, """
				{"nome": "Ré", "tipoPessoa": "PF", "documento": "%s", "polo": "TERCEIRO"}""".formatted(CPF_ANA));
		api.excluir(proprietario, parte);

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=PROCESSO&entidadeId=" + processo, 6);

		assertThat(registros).extracting(registro -> registro.get("acao")).containsExactly(
				"PROCESSO_PARTE_REMOVIDA", "PROCESSO_PARTE_ALTERADA", "PROCESSO_PARTE_ADICIONADA",
				"PROCESSO_ADVOGADOS_ALTERADOS", "PROCESSO_CLIENTES_ALTERADOS", "PROCESSO_CADASTRADO");
		assertThat(registros.get(4).get("antes")).isEqualTo(Map.of("clienteIds", List.of()));
		assertThat(registros.get(4).get("depois")).isEqualTo(Map.of("clienteIds", List.of(ana.toString())));
		assertThat(registros.get(3).get("depois"))
				.isEqualTo(Map.of("advogadoIds", List.of(escritorio.usuarioId().toString())));
		assertThat(registros.get(2).get("depois")).isEqualTo(Map.of("parteId", parteId, "nome", "Ré",
				"tipoPessoa", "PF", "documento", CPF_ANA, "polo", "PASSIVO"));
		assertThat(registros.get(1).get("antes")).isEqualTo(Map.of("parteId", parteId, "polo", "PASSIVO"));
		assertThat(registros.get(1).get("depois")).isEqualTo(Map.of("parteId", parteId, "polo", "TERCEIRO"));
		assertThat(registros.get(0).get("antes")).isEqualTo(Map.of("parteId", parteId, "nome", "Ré",
				"tipoPessoa", "PF", "documento", CPF_ANA, "polo", "TERCEIRO"));
	}

	// ---------------------------------------------------------------------- apoio

	private String envolvidos() {
		return "/api/processos/" + processo + "/envolvidos";
	}

	private UUID cliente(String nome) {
		MvcTestResult resposta = api.cadastrarCliente(proprietario, nome, cpf());
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

}
