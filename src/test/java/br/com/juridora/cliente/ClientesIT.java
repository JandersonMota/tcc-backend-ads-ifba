package br.com.juridora.cliente;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static br.com.juridora.ApoioApi.cpf;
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
 * HU13 – clientes PF e PJ pela API, com PostgreSQL real e a aplicação conectada como
 * {@code app_user} (RLS valendo). O limite de clientes ativos do plano (RN09) é reduzido a 3
 * aqui, para testar o bloqueio sem cadastrar 50.
 */
@SpringBootTest(properties = "juridora.planos.free.clientes=3")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ClientesIT {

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
	void cadastraPessoaFisicaComOsDadosNormalizados() {
		MvcTestResult resposta = api.postar(proprietario, "/api/clientes", """
				{"tipo": "PF", "nome": " Ana Souza ", "documento": "529.982.247-25", "email": "Ana@Exemplo.com",
				 "nacionalidade": " brasileira ", "estadoCivil": "CASADO", "profissao": "Engenheira",
				 "telefones": ["(71) 99999-0000", "71 3333-4444", "", "71999990000"],
				 "endereco": {"cep": "40000-000", "logradouro": "Av. Sete", "numero": "100", "bairro": "Centro",
				              "cidade": "Salvador", "uf": "ba"}}""");

		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		String id = campo(resposta, "$.id");
		assertThat(resposta.getResponse().getHeader(HttpHeaders.LOCATION)).isEqualTo("/api/clientes/" + id);
		assertThat(campo(resposta, "$.tipo")).isEqualTo("PF");
		assertThat(campo(resposta, "$.nome")).isEqualTo("Ana Souza");
		assertThat(campo(resposta, "$.documento")).isEqualTo("52998224725");
		assertThat(campo(resposta, "$.email")).isEqualTo("ana@exemplo.com");
		assertThat(campo(resposta, "$.nacionalidade")).isEqualTo("brasileira");
		assertThat(campo(resposta, "$.estadoCivil")).isEqualTo("CASADO");
		assertThat(campo(resposta, "$.profissao")).isEqualTo("Engenheira");
		assertThat(JsonPath.<List<String>>read(corpo(resposta), "$.telefones"))
				.containsExactly("71999990000", "7133334444");
		assertThat(campo(resposta, "$.endereco.cep")).isEqualTo("40000000");
		assertThat(campo(resposta, "$.endereco.uf")).isEqualTo("BA");
		assertThat(campo(resposta, "$.endereco.complemento")).isEqualTo("null");
		assertThat(campo(resposta, "$.ativo")).isEqualTo("true");
		assertThat(campo(resposta, "$.cadastradoEm")).isNotEqualTo("null");

		MvcTestResult buscado = api.obter(proprietario, "/api/clientes/" + id);
		assertThat(buscado).hasStatus(HttpStatus.OK);
		assertThat(campo(buscado, "$.nome")).isEqualTo("Ana Souza");
	}

	@Test
	void cadastraPessoaJuridicaComCnpjAlfanumericoESemEndereco() {
		MvcTestResult resposta = api.postar(proprietario, "/api/clientes", """
				{"tipo": "PJ", "nome": "Empresa X Ltda", "documento": "12.ABC.345/01DE-35",
				 "telefones": ["(71) 3333-4444"]}""");

		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		assertThat(campo(resposta, "$.documento")).isEqualTo("12ABC34501DE35");
		assertThat(campo(resposta, "$.estadoCivil")).isEqualTo("null");
		assertThat(JsonPath.<List<String>>read(corpo(resposta), "$.telefones")).containsExactly("7133334444");
		assertThat(campo(resposta, "$.endereco")).isEqualTo("null");
	}

	@Test
	void dadosInvalidosRespondem400() {
		String telefone = """
				"telefones": ["71999990000"]""";
		List<String> corpos = List.of(
				"""
				{"tipo": "PF", "nome": "Ana", "documento": "529.982.247-24", %s}""".formatted(telefone),
				"""
				{"tipo": "PJ", "nome": "Empresa", "documento": "11.222.333/0001-82", %s}""".formatted(telefone),
				"""
				{"tipo": "PJ", "nome": "Empresa", "documento": "529.982.247-25", %s}""".formatted(telefone),
				"""
				{"nome": "Ana", "documento": "529.982.247-25", %s}""".formatted(telefone),
				"""
				{"tipo": "XX", "nome": "Ana", "documento": "529.982.247-25", %s}""".formatted(telefone),
				"""
				{"tipo": "PF", "nome": " ", "documento": "529.982.247-25", %s}""".formatted(telefone),
				"""
				{"tipo": "PF", "nome": "Ana", "documento": "529.982.247-25", %s, "email": "sem-arroba"}"""
					.formatted(telefone),
				"""
				{"tipo": "PF", "nome": "Ana", "documento": "529.982.247-25", %s, "endereco": {"uf": "XX"}}"""
					.formatted(telefone),
				"""
				{"tipo": "PJ", "nome": "Empresa", "documento": "11.222.333/0001-81", %s, "profissao": "Comércio"}"""
					.formatted(telefone),
				"""
				{"tipo": "PF", "nome": "Ana", "documento": "529.982.247-25", %s, "estadoCivil": "NAMORANDO"}"""
					.formatted(telefone),
				"""
				{"tipo": "PF", "nome": "Ana", "documento": "529.982.247-25"}""",
				"""
				{"tipo": "PF", "nome": "Ana", "documento": "529.982.247-25", "telefones": []}""",
				"""
				{"tipo": "PF", "nome": "Ana", "documento": "529.982.247-25", "telefones": [" "]}""",
				"""
				{"tipo": "PF", "nome": "Ana", "documento": "529.982.247-25", "telefones": ["9999-0000"]}""",
				"""
				{"tipo": "PF", "nome": "Ana", "documento": "529.982.247-25",
				 "telefones": ["7130000001", "7130000002", "7130000003", "7130000004", "7130000005", "7130000006"]}""");

		assertThat(corpos).allSatisfy(json -> assertThat(api.postar(proprietario, "/api/clientes", json))
				.as(json).hasStatus(HttpStatus.BAD_REQUEST));
		assertThat(JsonPath.<List<?>>read(corpo(api.obter(proprietario, "/api/clientes")), "$.content")).isEmpty();
	}

	@Test
	void documentoRepetidoNoEscritorioResponde409MasEmOutroEscritorioEPermitido() {
		String documento = cpf();
		UUID primeiro = UUID.fromString(campo(api.cadastrarCliente(proprietario, "Ana", documento), "$.id"));
		api.acionar(proprietario, "/api/clientes/" + primeiro + "/desativar");

		String comPontuacao = documento.substring(0, 3) + "." + documento.substring(3, 6) + "."
				+ documento.substring(6, 9) + "-" + documento.substring(9);
		MvcTestResult repetido = api.cadastrarCliente(proprietario, "Outra Ana", comPontuacao);

		assertThat(repetido).hasStatus(HttpStatus.CONFLICT);
		assertThat(campo(repetido, "$.type")).isEqualTo("/problemas/documento-ja-cadastrado");
		String outro = api.token(api.cadastrarEscritorio().email());
		assertThat(api.cadastrarCliente(outro, "Ana", documento)).hasStatus(HttpStatus.CREATED);
	}

	@Test
	void tenantIdEnviadoNoCorpoEIgnorado() {
		Cadastro outroEscritorio = api.cadastrarEscritorio();
		String outro = api.token(outroEscritorio.email());

		MvcTestResult resposta = api.postar(proprietario, "/api/clientes", """
				{"tipo": "PF", "nome": "Ana", "documento": "%s", "telefones": ["71999990000"], "tenantId": "%s"}"""
				.formatted(cpf(), outroEscritorio.escritorioId()));

		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		String cliente = "/api/clientes/" + campo(resposta, "$.id");
		assertThat(api.obter(proprietario, cliente)).hasStatus(HttpStatus.OK);
		assertThat(api.obter(outro, cliente)).hasStatus(HttpStatus.NOT_FOUND);
	}

	// ------------------------------------------------------------------ consulta

	@Test
	void listaPorNomeComBuscaPorNomeOuDocumentoESituacao() {
		String cpfAna = cpf();
		UUID ana = UUID.fromString(campo(api.cadastrarCliente(proprietario, "Ana Souza", cpfAna), "$.id"));
		UUID bruno = UUID.fromString(campo(api.cadastrarCliente(proprietario, "Bruno Lima", cpf()), "$.id"));
		api.acionar(proprietario, "/api/clientes/" + bruno + "/desativar");

		assertThat(ids("")).containsExactly(ana.toString());
		assertThat(ids("situacao=DESATIVADO")).containsExactly(bruno.toString());
		assertThat(ids("situacao=TODOS")).containsExactly(ana.toString(), bruno.toString());
		assertThat(ids("situacao=TODOS&busca=SOUZA")).containsExactly(ana.toString());
		String trechoFormatado = cpfAna.substring(3, 6) + "." + cpfAna.substring(6, 9);
		assertThat(ids("situacao=TODOS&busca=" + trechoFormatado)).containsExactly(ana.toString());
		assertThat(ids("situacao=TODOS&busca=%25")).isEmpty();
		assertThat(api.obter(proprietario, "/api/clientes?situacao=QUALQUER")).hasStatus(HttpStatus.BAD_REQUEST);

		MvcTestResult pagina = api.obter(proprietario, "/api/clientes?situacao=TODOS&size=1&page=1");
		assertThat(campo(pagina, "$.page.totalElements")).isEqualTo("2");
		assertThat(campo(pagina, "$.content[0].id")).isEqualTo(bruno.toString());
	}

	@Test
	void clientesDeOutroEscritorioNaoAparecemERespondem404() {
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID doOutro = api.cliente(outro);
		String cliente = "/api/clientes/" + doOutro;

		List<MvcTestResult> respostas = List.of(
				api.obter(proprietario, cliente),
				api.alterar(proprietario, cliente, """
						{"tipo": "PF", "nome": "Invadido", "documento": "%s", "telefones": ["71999990000"]}""".formatted(cpf())),
				api.acionar(proprietario, cliente + "/desativar"),
				api.acionar(proprietario, cliente + "/reativar"),
				api.excluir(proprietario, cliente));

		assertThat(respostas).allSatisfy(resposta -> {
			assertThat(resposta).hasStatus(HttpStatus.NOT_FOUND);
			assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/cliente-nao-encontrado");
		});
		assertThat(ids("situacao=TODOS")).isEmpty();
		assertThat(campo(api.obter(outro, cliente), "$.nome")).isEqualTo("Cliente");
		assertThat(campo(api.obter(outro, cliente), "$.ativo")).isEqualTo("true");
	}

	// -------------------------------------------------------------------- edição

	@Test
	void editaOCadastroInteiroInclusiveDeClienteDesativado() {
		UUID id = api.cliente(proprietario);
		String cliente = "/api/clientes/" + id;
		api.acionar(proprietario, cliente + "/desativar");

		MvcTestResult resposta = api.alterar(proprietario, cliente, """
				{"tipo": "PJ", "nome": "Ana Ltda", "documento": "11.222.333/0001-81", "telefones": ["71 3333-4444"]}""");

		assertThat(resposta).hasStatus(HttpStatus.OK);
		assertThat(campo(resposta, "$.tipo")).isEqualTo("PJ");
		assertThat(campo(resposta, "$.documento")).isEqualTo("11222333000181");
		assertThat(JsonPath.<List<String>>read(corpo(resposta), "$.telefones")).containsExactly("7133334444");
		assertThat(campo(resposta, "$.ativo")).isEqualTo("false");
		assertThat(campo(api.obter(proprietario, cliente), "$.nome")).isEqualTo("Ana Ltda");
	}

	@Test
	void editarParaODocumentoDeOutroClienteResponde409() {
		String documento = cpf();
		api.cadastrarCliente(proprietario, "Ana", documento);
		UUID bruno = api.cliente(proprietario);

		MvcTestResult resposta = api.alterar(proprietario, "/api/clientes/" + bruno, """
				{"tipo": "PF", "nome": "Bruno", "documento": "%s", "telefones": ["71999990000"]}""".formatted(documento));

		assertThat(resposta).hasStatus(HttpStatus.CONFLICT);
		assertThat(campo(api.obter(proprietario, "/api/clientes/" + bruno), "$.nome")).isEqualTo("Cliente");
	}

	// ----------------------------------------------------------- limite do plano

	@Test
	void limiteDoPlanoContaDesativadosESoAExclusaoLiberaVaga() {
		UUID primeiro = api.cliente(proprietario);
		UUID segundo = api.cliente(proprietario);
		api.cliente(proprietario);

		MvcTestResult alemDoLimite = api.cadastrarCliente(proprietario, "Quarto", cpf());
		assertThat(alemDoLimite).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(alemDoLimite, "$.type")).isEqualTo("/problemas/limite-do-plano");
		assertThat(campo(alemDoLimite, "$.detail")).isEqualTo("O plano do escritório permite até 3 clientes."
				+ " Para cadastrar outro cliente, exclua um cliente para liberar espaço.");

		// Desativado continua contando: não libera vaga.
		assertThat(api.acionar(proprietario, "/api/clientes/" + primeiro + "/desativar"))
				.hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.cadastrarCliente(proprietario, "Quarto", cpf())).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		// Reativar, ler e editar continuam liberados no limite.
		assertThat(api.acionar(proprietario, "/api/clientes/" + primeiro + "/reativar"))
				.hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.obter(proprietario, "/api/clientes/" + primeiro)).hasStatus(HttpStatus.OK);
		assertThat(api.alterar(proprietario, "/api/clientes/" + primeiro, """
				{"tipo": "PF", "nome": "Primeiro", "documento": "%s", "telefones": ["71999990000"]}"""
				.formatted(cpf()))).hasStatus(HttpStatus.OK);

		// Só a exclusão libera vaga.
		assertThat(api.excluir(proprietario, "/api/clientes/" + segundo)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.cadastrarCliente(proprietario, "Quarto", cpf())).hasStatus(HttpStatus.CREATED);
	}

	// ------------------------------------------------------------------ exclusão

	@Test
	void excluiOClienteDeVezELiberaODocumento() {
		String documento = cpf();
		String cliente = "/api/clientes/" + campo(api.cadastrarCliente(proprietario, "Ana", documento), "$.id");

		assertThat(api.excluir(proprietario, cliente)).hasStatus(HttpStatus.NO_CONTENT);

		assertThat(api.obter(proprietario, cliente)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.excluir(proprietario, cliente)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.cadastrarCliente(proprietario, "Ana", documento)).hasStatus(HttpStatus.CREATED);
	}

	// ------------------------------------------------------------------ auditoria

	@Test
	void cadaOperacaoFicaNaAuditoriaComAntesEDepois() {
		MvcTestResult cadastro = api.postar(proprietario, "/api/clientes", """
				{"tipo": "PF", "nome": "Ana", "documento": "529.982.247-25", "email": "ana@exemplo.com",
				 "telefones": ["7133334444"]}""");
		String id = campo(cadastro, "$.id");
		String cliente = "/api/clientes/" + id;
		api.alterar(proprietario, cliente, """
				{"tipo": "PF", "nome": "Ana Souza", "documento": "52998224725", "email": "ana@exemplo.com",
				 "telefones": ["71999990000"]}""");
		// Mesmos dados: não gera registro.
		api.alterar(proprietario, cliente, """
				{"tipo": "PF", "nome": "Ana Souza", "documento": "529.982.247-25", "email": "ANA@exemplo.com",
				 "telefones": ["(71) 99999-0000"]}""");
		api.acionar(proprietario, cliente + "/desativar");
		api.acionar(proprietario, cliente + "/desativar");
		api.acionar(proprietario, cliente + "/reativar");
		api.excluir(proprietario, cliente);

		List<Map<String, Object>> registros =
				api.registrosDeAuditoria(proprietario, "entidade=CLIENTE&entidadeId=" + id, 5);

		assertThat(registros).extracting(registro -> registro.get("acao")).containsExactly("CLIENTE_EXCLUIDO",
				"CLIENTE_REATIVADO", "CLIENTE_DESATIVADO", "CLIENTE_ALTERADO", "CLIENTE_CADASTRADO");
		assertThat(registros).allSatisfy(registro ->
				assertThat(registro.get("usuarioId")).isEqualTo(escritorio.usuarioId().toString()));
		assertThat(registros.get(4).get("depois")).isEqualTo(Map.of("tipo", "PF", "nome", "Ana",
				"documento", "52998224725", "email", "ana@exemplo.com", "telefones", List.of("7133334444"),
				"ativo", true));
		assertThat(registros.get(3).get("antes")).isEqualTo(
				Map.of("nome", "Ana", "telefones", List.of("7133334444")));
		assertThat(registros.get(3).get("depois")).isEqualTo(
				Map.of("nome", "Ana Souza", "telefones", List.of("71999990000")));
		assertThat(registros.get(0).get("antes")).isEqualTo(Map.of("tipo", "PF", "nome", "Ana Souza",
				"documento", "52998224725"));
		assertThat(registros.get(0).get("depois")).isEqualTo(Map.of());
	}

	// ------------------------------------------------------------------ apoio

	private List<String> ids(String consulta) {
		MvcTestResult resposta = api.obter(proprietario, "/api/clientes" + (consulta.isEmpty() ? "" : "?" + consulta));
		assertThat(resposta).hasStatus(HttpStatus.OK);
		return JsonPath.read(corpo(resposta), "$.content[*].id");
	}

}
