package br.com.juridora.autorizacao;

import static br.com.juridora.ApoioApi.campo;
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
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * HU30 – permissões individuais por usuário (RF07, RN06), com PostgreSQL real. Só o proprietário
 * concede e revoga; efetivas = grupo + concedidas − revogadas; vale no próximo login.
 */
@SpringBootTest(properties = "juridora.planos.free.usuarios-ativos=10")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PermissoesIndividuaisIT {

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	Cadastro escritorio;

	String proprietario;

	String email;

	UUID joao;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		escritorio = api.cadastrarEscritorio();
		proprietario = api.token(escritorio.email());
		email = emailUnico();
		joao = api.membro(proprietario, email, "Usuário");
	}

	@Test
	void concedidaLiberaERevogadaBloqueiaNoProximoLogin() {
		String tokenAntigo = api.token(email);
		UUID atividade = api.atividade(proprietario);

		MvcTestResult definidas = api.definirPermissoesIndividuais(proprietario, joao,
				List.of("FINANCEIRO_VISUALIZAR"), List.of("ATIVIDADE_EDITAR"));

		assertThat(definidas).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(definidas), "$.concedidas"))
				.containsExactly("FINANCEIRO_VISUALIZAR");
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(definidas), "$.revogadas"))
				.containsExactly("ATIVIDADE_EDITAR");
		List<String> efetivas = JsonPath.read(ApoioApi.corpo(definidas), "$.efetivas");
		assertThat(efetivas).contains("FINANCEIRO_VISUALIZAR").doesNotContain("ATIVIDADE_EDITAR");
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(definidas), "$.doGrupo")).contains("ATIVIDADE_EDITAR");

		// O token antigo continua com as permissões do grupo até expirar (vale no próximo login).
		assertThat(api.obter(tokenAntigo, "/api/financeiro/honorarios")).hasStatus(HttpStatus.FORBIDDEN);

		String tokenNovo = api.token(email);
		assertThat(api.obter(tokenNovo, "/api/financeiro/honorarios")).hasStatus(HttpStatus.OK);
		MvcTestResult revogada = api.alterar(tokenNovo, "/api/atividades/" + atividade, "{\"titulo\": \"Editada\"}");
		assertThat(revogada).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(api.perfil(tokenNovo)), "$.permissoes"))
				.isEqualTo(efetivas.stream().sorted().toList());
	}

	@Test
	void consultaMostraGrupoExcecoesEEfetivasELimparVoltaAoGrupo() {
		api.definirPermissoesIndividuais(proprietario, joao, List.of("CLIENTE_CRIAR"), List.of());

		MvcTestResult consulta = api.obter(proprietario, "/api/usuarios/" + joao + "/permissoes");
		assertThat(consulta).hasStatus(HttpStatus.OK);
		assertThat(campo(consulta, "$.usuarioId")).isEqualTo(joao.toString());
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(consulta), "$.concedidas"))
				.containsExactly("CLIENTE_CRIAR");

		MvcTestResult limpa = api.definirPermissoesIndividuais(proprietario, joao, List.of(), List.of());
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(limpa), "$.efetivas"))
				.isEqualTo(JsonPath.<List<String>>read(ApoioApi.corpo(limpa), "$.doGrupo"));
	}

	@Test
	void redundanteEAceitaEContinuaValendoQuandoOGrupoMuda() {
		UUID gerente = api.grupo(proprietario, "Gerente");
		UUID usuario = api.grupo(proprietario, "Usuário");
		api.trocarGrupo(proprietario, joao, gerente);

		// O Gerente já tem FINANCEIRO_VISUALIZAR; a concessão fica guardada mesmo assim.
		MvcTestResult redundante = api.definirPermissoesIndividuais(proprietario, joao,
				List.of("FINANCEIRO_VISUALIZAR"), List.of("AUDITORIA_VISUALIZAR"));
		assertThat(redundante).hasStatus(HttpStatus.OK);

		api.trocarGrupo(proprietario, joao, usuario);
		MvcTestResult depois = api.obter(proprietario, "/api/usuarios/" + joao + "/permissoes");
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(depois), "$.doGrupo"))
				.doesNotContain("FINANCEIRO_VISUALIZAR");
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(depois), "$.efetivas"))
				.contains("FINANCEIRO_VISUALIZAR");
	}

	@Test
	void listasInvalidasRespondem400SemMudarNada() {
		api.definirPermissoesIndividuais(proprietario, joao, List.of("CLIENTE_CRIAR"), List.of());

		assertThat(api.definirPermissoesIndividuais(proprietario, joao, List.of("CLIENTE_CRIAR"),
				List.of("CLIENTE_CRIAR"))).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.definirPermissoesIndividuais(proprietario, joao, List.of("NAO_EXISTE"), List.of()))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.alterar(proprietario, "/api/usuarios/" + joao + "/permissoes", "{\"concedidas\": []}"))
				.hasStatus(HttpStatus.BAD_REQUEST);

		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(api.obter(proprietario,
				"/api/usuarios/" + joao + "/permissoes")), "$.concedidas")).containsExactly("CLIENTE_CRIAR");
	}

	@Test
	void proprietarioNaoRecebeExcecoesESemAPermissaoDeConfigurarNinguemGerencia() {
		MvcTestResult doDono = api.definirPermissoesIndividuais(proprietario, escritorio.usuarioId(), List.of(),
				List.of("AUDITORIA_VISUALIZAR"));
		assertThat(doDono).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(doDono, "$.type")).isEqualTo("/problemas/permissoes-do-proprietario");

		// Com o catálogo inteiro menos USUARIO_PERMISSOES_CONFIGURAR, não gerencia.
		String quaseDono = tokenComTodasAsPermissoesMenosConfigurar();
		assertThat(api.obter(quaseDono, "/api/usuarios/" + joao + "/permissoes")).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(api.definirPermissoesIndividuais(quaseDono, joao, List.of("AUDITORIA_VISUALIZAR"), List.of()))
				.hasStatus(HttpStatus.FORBIDDEN);
	}

	@Test
	void quemRecebeAPermissaoDeConfigurarSoConcedeOQueTemENaoMexeNasProprias() {
		String emailDaMaria = emailUnico();
		UUID maria = api.membro(proprietario, emailDaMaria, "Usuário");
		assertThat(api.definirPermissoesIndividuais(proprietario, maria,
				List.of("USUARIO_PERMISSOES_CONFIGURAR", "CLIENTE_CRIAR"), List.of())).hasStatus(HttpStatus.OK);
		String configuradora = api.token(emailDaMaria);

		assertThat(api.obter(configuradora, "/api/usuarios/" + joao + "/permissoes")).hasStatus(HttpStatus.OK);
		assertThat(api.definirPermissoesIndividuais(configuradora, joao, List.of("CLIENTE_CRIAR"), List.of()))
				.hasStatus(HttpStatus.OK);

		MvcTestResult foraDoAlcance = api.definirPermissoesIndividuais(configuradora, joao,
				List.of("CLIENTE_CRIAR", "AUDITORIA_VISUALIZAR"), List.of());
		assertThat(foraDoAlcance).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(campo(foraDoAlcance, "$.detail")).contains("AUDITORIA_VISUALIZAR");
		MvcTestResult asProprias = api.definirPermissoesIndividuais(configuradora, maria,
				List.of("USUARIO_PERMISSOES_CONFIGURAR"), List.of());
		assertThat(asProprias).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(asProprias, "$.type")).isEqualTo("/problemas/auto-alteracao-de-permissoes");
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(api.obter(proprietario,
				"/api/usuarios/" + joao + "/permissoes")), "$.concedidas")).containsExactly("CLIENTE_CRIAR");
	}

	@Test
	void usuarioDeOutroEscritorioResponde404() {
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID alheio = api.membro(outro, emailUnico(), "Usuário");

		for (MvcTestResult resposta : List.of(api.obter(proprietario, "/api/usuarios/" + alheio + "/permissoes"),
				api.definirPermissoesIndividuais(proprietario, alheio, List.of("CLIENTE_CRIAR"), List.of()))) {
			assertThat(resposta).hasStatus(HttpStatus.NOT_FOUND);
		}
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(api.obter(outro,
				"/api/usuarios/" + alheio + "/permissoes")), "$.concedidas")).isEmpty();
	}

	@Test
	void mudancaFicaNaAuditoriaSoQuandoMuda() {
		api.definirPermissoesIndividuais(proprietario, joao, List.of("CLIENTE_CRIAR"), List.of());
		// Mesmo conjunto: não gera registro.
		api.definirPermissoesIndividuais(proprietario, joao, List.of("CLIENTE_CRIAR"), List.of());
		api.definirPermissoesIndividuais(proprietario, joao, List.of(), List.of("ATIVIDADE_EDITAR"));

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=USUARIO&entidadeId=" + joao + "&acao=USUARIO_PERMISSOES_ALTERADAS", 2);

		assertThat(registros).hasSize(2);
		assertThat(registros.get(0).get("antes"))
				.isEqualTo(Map.of("concedidas", List.of("CLIENTE_CRIAR"), "revogadas", List.of()));
		assertThat(registros.get(0).get("depois"))
				.isEqualTo(Map.of("concedidas", List.of(), "revogadas", List.of("ATIVIDADE_EDITAR")));
		assertThat(registros.get(0).get("usuarioId")).isEqualTo(escritorio.usuarioId().toString());
	}

	private String tokenComTodasAsPermissoesMenosConfigurar() {
		String[] catalogo = java.util.Arrays.stream(br.com.juridora.autorizacao.dominio.modelo.Permissao.values())
				.map(Enum::name).filter(nome -> !nome.equals("USUARIO_PERMISSOES_CONFIGURAR")).toArray(String[]::new);
		UUID grupo = UUID.fromString(campo(api.criarGrupo(proprietario, "Quase dono", catalogo), "$.id"));
		String emailDoQuaseDono = emailUnico();
		assertThat(api.cadastrarUsuario(proprietario, emailDoQuaseDono, grupo)).hasStatus(HttpStatus.CREATED);
		return api.token(emailDoQuaseDono);
	}

}
