package br.com.juridora.auditoria;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.emailUnico;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.juridora.ApoioApi;
import br.com.juridora.ApoioApi.Cadastro;
import br.com.juridora.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * HU12 – registro de auditoria das alterações do escritório e a consulta pela API, com
 * PostgreSQL real e RLS valendo. A gravação acontece depois do commit, em outra thread: as
 * consultas esperam o registro aparecer ({@link ApoioApi#registrosDeAuditoria}).
 * O plano Free permite 2 usuários ativos (RN09): o proprietário e mais um.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuditoriaIT {

	@Autowired
	MockMvcTester mvc;

	@Autowired
	JdbcTemplate jdbc;

	ApoioApi api;

	Cadastro escritorio;

	String proprietario;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		escritorio = api.cadastrarEscritorio();
		proprietario = api.token(escritorio.email());
	}

	// ------------------------------------------------------ o que é registrado

	@Test
	void cadastroDoEscritorioRegistraOEscritorioEOProprietario() {
		String id = escritorio.escritorioId().toString();
		Map<String, Object> doEscritorio = unico("acao=ESCRITORIO_CADASTRADO");
		assertThat(doEscritorio).containsEntry("entidade", "ESCRITORIO").containsEntry("entidadeId", id)
				.containsEntry("usuarioId", null);
		assertThat(depois(doEscritorio)).containsKey("nome");

		Map<String, Object> doProprietario = unico("acao=USUARIO_CADASTRADO");
		assertThat(doProprietario).containsEntry("usuarioId", escritorio.usuarioId().toString())
				.containsEntry("entidadeId", escritorio.usuarioId().toString());
		assertThat(depois(doProprietario)).containsEntry("email", escritorio.email())
				.containsEntry("proprietario", true).doesNotContainKeys("senha", "senhaHash");
		assertThat(antes(doProprietario)).isEmpty();
	}

	@Test
	void gestaoDeUsuariosRegistraQuemQuandoOQueEAntesDepois() {
		Instant inicio = Instant.now();
		String email = emailUnico();
		UUID membro = api.membro(proprietario, email, "Advogado");
		String novoEmail = emailUnico();
		assertThat(api.alterar(proprietario, "/api/usuarios/" + membro, """
				{"nome": "Bruno Costa", "email": "%s"}""".formatted(novoEmail))).hasStatus(HttpStatus.OK);
		UUID estagiario = api.grupo(proprietario, "Estagiário");
		assertThat(api.trocarGrupo(proprietario, membro, estagiario)).hasStatus(HttpStatus.OK);
		assertThat(api.acionar(proprietario, "/api/usuarios/" + membro + "/desativar"))
				.hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.acionar(proprietario, "/api/usuarios/" + membro + "/reativar"))
				.hasStatus(HttpStatus.NO_CONTENT);

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario, "entidadeId=" + membro, 5);

		// Do mais recente para o mais antigo.
		assertThat(registros).extracting(registro -> registro.get("acao")).containsExactly(
				"USUARIO_REATIVADO", "USUARIO_DESATIVADO", "USUARIO_GRUPO_ALTERADO", "USUARIO_ALTERADO",
				"USUARIO_CADASTRADO");
		assertThat(registros).allSatisfy(registro -> {
			assertThat(registro).containsEntry("usuarioId", escritorio.usuarioId().toString())
					.containsEntry("entidade", "USUARIO");
			assertThat(Instant.parse((String) registro.get("ocorridoEm"))).isAfterOrEqualTo(inicio.minusSeconds(1));
		});
		Map<String, Object> alterado = registros.get(3);
		assertThat(antes(alterado)).containsEntry("nome", "Membro").containsEntry("email", email);
		assertThat(depois(alterado)).containsEntry("nome", "Bruno Costa").containsEntry("email", novoEmail);
		Map<String, Object> troca = registros.get(2);
		assertThat(antes(troca)).containsEntry("grupoId", api.grupo(proprietario, "Advogado").toString());
		assertThat(depois(troca)).containsEntry("grupoId", estagiario.toString());
		assertThat(antes(registros.get(1))).containsEntry("ativo", true);
		assertThat(depois(registros.get(1))).containsEntry("ativo", false);
	}

	@Test
	void gruposRegistramCriacaoRenomeacaoPermissoesEExclusao() {
		UUID grupo = api.grupoPersonalizado(proprietario, "Financeiro", "FINANCEIRO_VISUALIZAR");
		String uri = "/api/grupos/" + grupo;
		assertThat(api.alterar(proprietario, uri, "{\"nome\": \"Contas\"}")).hasStatus(HttpStatus.OK);
		assertThat(api.alterar(proprietario, uri + "/permissoes",
				"{\"permissoes\": [\"FINANCEIRO_CRIAR\", \"CLIENTE_VISUALIZAR\"]}")).hasStatus(HttpStatus.OK);
		assertThat(api.excluir(proprietario, uri)).hasStatus(HttpStatus.NO_CONTENT);

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario, "entidadeId=" + grupo, 4);

		assertThat(registros).extracting(registro -> registro.get("acao")).containsExactly(
				"GRUPO_EXCLUIDO", "GRUPO_PERMISSOES_ALTERADAS", "GRUPO_RENOMEADO", "GRUPO_CRIADO");
		assertThat(depois(registros.get(3))).containsEntry("nome", "Financeiro")
				.containsEntry("permissoes", List.of("FINANCEIRO_VISUALIZAR"));
		assertThat(antes(registros.get(2))).containsEntry("nome", "Financeiro");
		assertThat(depois(registros.get(2))).containsEntry("nome", "Contas");
		assertThat(antes(registros.get(1))).containsEntry("permissoes", List.of("FINANCEIRO_VISUALIZAR"));
		assertThat(depois(registros.get(1)))
				.containsEntry("permissoes", List.of("CLIENTE_VISUALIZAR", "FINANCEIRO_CRIAR"));
		assertThat(antes(registros.get(0))).containsEntry("nome", "Contas");
		assertThat(depois(registros.get(0))).isEmpty();
	}

	@Test
	void operacaoSemMudancaNaoGeraRegistro() {
		String email = emailUnico();
		UUID membro = api.membro(proprietario, email, "Advogado");
		// Mesmos dados, mesmo grupo e desativar duas vezes: nada muda na segunda.
		assertThat(api.alterar(proprietario, "/api/usuarios/" + membro, """
				{"nome": "Membro", "email": "%s"}""".formatted(email))).hasStatus(HttpStatus.OK);
		assertThat(api.trocarGrupo(proprietario, membro, api.grupo(proprietario, "Advogado")))
				.hasStatus(HttpStatus.OK);
		api.acionar(proprietario, "/api/usuarios/" + membro + "/desativar");
		api.acionar(proprietario, "/api/usuarios/" + membro + "/desativar");
		// Marca de fim: quando este registro aparece, os anteriores já foram gravados.
		api.acionar(proprietario, "/api/usuarios/" + membro + "/reativar");

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidadeId=" + membro + "&acao=USUARIO_REATIVADO", 1);

		assertThat(registros).hasSize(1);
		assertThat(api.registrosDeAuditoria(proprietario, "entidadeId=" + membro, 3))
				.extracting(registro -> registro.get("acao"))
				.containsExactly("USUARIO_REATIVADO", "USUARIO_DESATIVADO", "USUARIO_CADASTRADO");
	}

	@Test
	void operacaoRecusadaNaoGeraRegistro() {
		UUID grupo = api.grupoPersonalizado(proprietario, "Financeiro");
		api.membro(proprietario, emailUnico(), "Financeiro");
		assertThat(api.excluir(proprietario, "/api/grupos/" + grupo)).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		// Marca de fim.
		assertThat(api.alterar(proprietario, "/api/grupos/" + grupo, "{\"nome\": \"Contas\"}"))
				.hasStatus(HttpStatus.OK);

		assertThat(api.registrosDeAuditoria(proprietario, "entidadeId=" + grupo, 2))
				.extracting(registro -> registro.get("acao"))
				.containsExactly("GRUPO_RENOMEADO", "GRUPO_CRIADO");
	}

	@Test
	void entregaPassaPeloRegistroDePublicacoesESaiDele() {
		UUID grupo = api.grupoPersonalizado(proprietario, "Financeiro");
		api.registrosDeAuditoria(proprietario, "entidadeId=" + grupo, 1);

		// Se a gravação falhasse, a publicação ficaria pendente e seria reentregue ao reiniciar.
		// Entregue, ela é apagada (completion-mode: delete).
		await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(jdbc.queryForObject("""
				SELECT count(*) FROM event_publication
				WHERE listener_id LIKE '%AuditoriaListener%' AND serialized_event LIKE ?""", Long.class,
				"%" + grupo + "%")).isZero());
	}

	// ---------------------------------------------------------------- filtros

	@Test
	void filtraPorEntidadeUsuarioAcaoEPeriodo() {
		api.grupoPersonalizado(proprietario, "Financeiro");
		api.registrosDeAuditoria(proprietario, "acao=GRUPO_CRIADO", 1);
		Instant depoisDoGrupo = Instant.now();
		UUID membro = api.membro(proprietario, emailUnico(), "Advogado");
		api.registrosDeAuditoria(proprietario, "entidadeId=" + membro, 1);

		assertThat(api.registrosDeAuditoria(proprietario, "entidade=GRUPO", 1))
				.extracting(registro -> registro.get("acao")).containsOnly("GRUPO_CRIADO");
		assertThat(api.registrosDeAuditoria(proprietario, "entidade=USUARIO", 2))
				.extracting(registro -> registro.get("acao")).containsOnly("USUARIO_CADASTRADO");
		assertThat(api.registrosDeAuditoria(proprietario, "usuario=" + escritorio.usuarioId(), 3))
				.extracting(registro -> registro.get("acao"))
				.containsExactly("USUARIO_CADASTRADO", "GRUPO_CRIADO", "USUARIO_CADASTRADO");
		assertThat(api.registrosDeAuditoria(proprietario, "de=" + depoisDoGrupo, 1))
				.extracting(registro -> registro.get("entidadeId")).containsExactly(membro.toString());
		assertThat(api.registrosDeAuditoria(proprietario, "ate=" + depoisDoGrupo, 3))
				.extracting(registro -> registro.get("acao"))
				.containsExactly("GRUPO_CRIADO", "USUARIO_CADASTRADO", "ESCRITORIO_CADASTRADO");
	}

	@Test
	void paginaDoMaisRecenteParaOMaisAntigo() {
		api.registrosDeAuditoria(proprietario, "", 2);

		MvcTestResult pagina = api.auditoria(proprietario, "size=1&page=1");

		assertThat(pagina).hasStatus(HttpStatus.OK);
		assertThat(campo(pagina, "$.page.totalElements")).isEqualTo("2");
		assertThat(campo(pagina, "$.content[0].acao")).isEqualTo("ESCRITORIO_CADASTRADO");
	}

	@Test
	void filtrosInvalidosRespondem400() {
		assertThat(api.auditoria(proprietario, "de=2026-11-28T10:00:00Z&ate=2026-11-27T10:00:00Z"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.auditoria(proprietario, "entidade=INEXISTENTE")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.auditoria(proprietario, "de=ontem")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	// ------------------------------------------------- isolamento e permissão

	@Test
	void cadaEscritorioSoVeOsProprios() {
		Cadastro outro = api.cadastrarEscritorio();
		String tokenOutro = api.token(outro.email());
		UUID grupoDoOutro = api.grupoPersonalizado(tokenOutro, "Financeiro");
		api.registrosDeAuditoria(tokenOutro, "entidadeId=" + grupoDoOutro, 1);

		List<Map<String, Object>> meus = api.registrosDeAuditoria(proprietario, "", 2);

		assertThat(meus).hasSize(2).extracting(registro -> registro.get("entidadeId"))
				.containsExactlyInAnyOrder(escritorio.escritorioId().toString(), escritorio.usuarioId().toString());
		assertThat(campo(api.auditoria(proprietario, "entidadeId=" + grupoDoOutro), "$.page.totalElements"))
				.isEqualTo("0");
	}

	@Test
	void consultarExigeAuditoriaVisualizar() {
		UUID auditores = api.grupoPersonalizado(proprietario, "Auditores", "AUDITORIA_VISUALIZAR");
		String email = emailUnico();
		UUID membro = api.membro(proprietario, email, "Advogado");
		String token = api.token(email);

		// O Advogado não tem a permissão (Matriz de Permissões §4).
		MvcTestResult semPermissao = api.auditoria(token, "");
		assertThat(semPermissao).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(campo(semPermissao, "$.type")).isEqualTo("/problemas/sem-permissao");

		// Com a permissão, mesmo sem ser proprietário, consulta (decisão D1 do plano da HU12).
		assertThat(api.trocarGrupo(proprietario, membro, auditores)).hasStatus(HttpStatus.OK);
		assertThat(api.auditoria(api.token(email), "")).hasStatus(HttpStatus.OK);
		assertThat(mvc.get().uri("/api/auditoria").exchange()).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	@Test
	void naoHaRotaParaAlterarOuExcluirRegistros() {
		Map<String, Object> registro = api.registrosDeAuditoria(proprietario, "", 1).getFirst();
		String uri = "/api/auditoria/" + registro.get("id");

		assertThat(api.excluir(proprietario, uri).getResponse().getStatus()).isIn(404, 405);
		assertThat(api.alterar(proprietario, uri, "{}").getResponse().getStatus()).isIn(404, 405);
	}

	// ------------------------------------------------------------------ apoio

	private Map<String, Object> unico(String consulta) {
		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario, consulta, 1);
		assertThat(registros).hasSize(1);
		return registros.getFirst();
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> antes(Map<String, Object> registro) {
		return (Map<String, Object>) registro.get("antes");
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> depois(Map<String, Object> registro) {
		return (Map<String, Object>) registro.get("depois");
	}

}
