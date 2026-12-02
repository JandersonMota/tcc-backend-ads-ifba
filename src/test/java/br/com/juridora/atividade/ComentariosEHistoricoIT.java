package br.com.juridora.atividade;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.emailUnico;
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
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * HU29 – comentários e histórico da atividade, com PostgreSQL real. Comentar exige só
 * {@code ATIVIDADE_VISUALIZAR}; o comentário é imutável; o histórico vem da auditoria e também
 * só exige {@code ATIVIDADE_VISUALIZAR}.
 */
@SpringBootTest(properties = "juridora.planos.free.usuarios-ativos=10")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ComentariosEHistoricoIT {

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	Cadastro escritorio;

	String proprietario;

	String usuario;

	UUID usuarioId;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		escritorio = api.cadastrarEscritorio();
		proprietario = api.token(escritorio.email());
		String email = emailUnico();
		usuarioId = api.membro(proprietario, email, "Usuário");
		usuario = api.token(email);
	}

	// ---------------------------------------------------------------- comentários

	@Test
	void quemSoVeAAtividadeComentaEAListaVemDoMaisAntigo() {
		UUID atividade = api.atividade(proprietario);

		MvcTestResult primeiro = api.comentar(proprietario, atividade, "  Pedi os documentos ao cliente.  ");
		assertThat(primeiro).hasStatus(HttpStatus.CREATED);
		String id = campo(primeiro, "$.id");
		assertThat(primeiro.getResponse().getHeader("Location"))
				.isEqualTo("/api/atividades/" + atividade + "/comentarios/" + id);
		assertThat(campo(primeiro, "$.texto")).isEqualTo("Pedi os documentos ao cliente.");
		assertThat(campo(primeiro, "$.autorId")).isEqualTo(escritorio.usuarioId().toString());

		// Grupo Usuário: só ATIVIDADE_VISUALIZAR e ATIVIDADE_EDITAR entre as de atividade.
		MvcTestResult segundo = api.comentar(usuario, atividade, "Documentos recebidos.");
		assertThat(segundo).hasStatus(HttpStatus.CREATED);
		assertThat(campo(segundo, "$.autorId")).isEqualTo(usuarioId.toString());

		MvcTestResult lista = api.obter(usuario, "/api/atividades/" + atividade + "/comentarios");
		assertThat(lista).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(lista), "$.content[*].texto"))
				.containsExactly("Pedi os documentos ao cliente.", "Documentos recebidos.");
		assertThat(campo(api.obter(usuario, "/api/atividades/" + atividade + "/comentarios/" + id), "$.texto"))
				.isEqualTo("Pedi os documentos ao cliente.");
	}

	@Test
	void comentaAtividadeConcluidaOuCancelada() {
		UUID atividade = api.atividade(proprietario);
		api.acionar(proprietario, "/api/atividades/" + atividade + "/cancelar");

		assertThat(api.comentar(proprietario, atividade, "Cancelada a pedido do cliente."))
				.hasStatus(HttpStatus.CREATED);
	}

	@Test
	void textoVazioOuLongoResponde400() {
		UUID atividade = api.atividade(proprietario);

		for (String invalido : List.of("", "   ", "x".repeat(5001))) {
			MvcTestResult resposta = api.comentar(proprietario, atividade, invalido);
			assertThat(resposta).as("texto de %d caracteres", invalido.length()).hasStatus(HttpStatus.BAD_REQUEST);
		}
		assertThat(api.postar(proprietario, "/api/atividades/" + atividade + "/comentarios", "{}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(JsonPath.<List<Object>>read(ApoioApi.corpo(api.obter(proprietario,
				"/api/atividades/" + atividade + "/comentarios")), "$.content")).isEmpty();
	}

	@Test
	void comentarioNaoEEditadoNemExcluido() {
		UUID atividade = api.atividade(proprietario);
		String comentario = "/api/atividades/" + atividade + "/comentarios/" + api.comentario(proprietario, atividade);

		assertThat(api.alterar(proprietario, comentario, "{\"texto\": \"Editado\"}").getResponse().getStatus())
				.isIn(404, 405);
		assertThat(api.excluir(proprietario, comentario).getResponse().getStatus()).isIn(404, 405);
		assertThat(campo(api.obter(proprietario, comentario), "$.texto")).isEqualTo("Comentário");
	}

	@Test
	void comentarioDeOutraAtividadeOuAtividadeDeOutroEscritorioResponde404() {
		UUID atividade = api.atividade(proprietario);
		UUID outraAtividade = api.atividade(proprietario);
		UUID comentario = api.comentario(proprietario, outraAtividade);
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID alheia = api.atividade(outro);
		api.comentario(outro, alheia);

		MvcTestResult deOutraAtividade = api.obter(proprietario,
				"/api/atividades/" + atividade + "/comentarios/" + comentario);
		assertThat(deOutraAtividade).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(deOutraAtividade, "$.type")).isEqualTo("/problemas/comentario-nao-encontrado");
		for (MvcTestResult resposta : List.of(
				api.obter(proprietario, "/api/atividades/" + alheia + "/comentarios"),
				api.comentar(proprietario, alheia, "Invasor"),
				api.obter(proprietario, "/api/atividades/" + alheia + "/historico"))) {
			assertThat(resposta).hasStatus(HttpStatus.NOT_FOUND);
			assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/atividade-nao-encontrada");
		}
	}

	@Test
	void excluirAAtividadeLevaOsComentarios() {
		UUID atividade = api.atividade(proprietario);
		api.comentario(proprietario, atividade);

		assertThat(api.excluir(proprietario, "/api/atividades/" + atividade)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.obter(proprietario, "/api/atividades/" + atividade + "/comentarios"))
				.hasStatus(HttpStatus.NOT_FOUND);
	}

	// ------------------------------------------------------------------ histórico

	@Test
	void historicoMostraCadaMudancaEComentarioSemAUDITORIA_VISUALIZAR() {
		UUID atividade = api.atividade(proprietario);
		api.alterar(proprietario, "/api/atividades/" + atividade, "{\"titulo\": \"Contestação\"}");
		api.delegar(proprietario, atividade, usuarioId);
		api.acionar(usuario, "/api/atividades/" + atividade + "/iniciar");
		api.comentar(usuario, atividade, "Começando a minuta.");

		// O grupo Usuário não tem AUDITORIA_VISUALIZAR, mas vê o histórico da atividade.
		assertThat(api.obter(usuario, "/api/auditoria")).hasStatus(HttpStatus.FORBIDDEN);
		List<Map<String, Object>> historico = historico(usuario, atividade, 5);

		assertThat(historico).extracting(registro -> registro.get("acao")).containsExactly("ATIVIDADE_COMENTADA",
				"ATIVIDADE_STATUS_ALTERADO", "ATIVIDADE_DELEGADA", "ATIVIDADE_ALTERADA", "ATIVIDADE_CRIADA");
		assertThat(historico.get(0).get("usuarioId")).isEqualTo(usuarioId.toString());
		assertThat(((Map<?, ?>) historico.get(0).get("depois")).get("texto")).isEqualTo("Começando a minuta.");
		assertThat(historico.get(3).get("antes")).isEqualTo(Map.of("titulo", "Atividade"));
		assertThat(historico.get(3).get("depois")).isEqualTo(Map.of("titulo", "Contestação"));
		assertThat(historico).allSatisfy(registro -> assertThat(registro.get("entidadeId"))
				.isEqualTo(atividade.toString()));
	}

	@Test
	void historicoSoTrazAAtividadePedida() {
		UUID atividade = api.atividade(proprietario);
		UUID outra = api.atividade(proprietario);
		api.comentario(proprietario, outra);

		assertThat(historico(proprietario, atividade, 1)).extracting(registro -> registro.get("acao"))
				.containsExactly("ATIVIDADE_CRIADA");
	}

	/** O histórico, esperando a auditoria (que grava depois do commit) chegar a {@code minimo} registros. */
	private List<Map<String, Object>> historico(String token, UUID atividade, int minimo) {
		String uri = "/api/atividades/" + atividade + "/historico";
		await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(
				JsonPath.<List<Object>>read(ApoioApi.corpo(api.obter(token, uri)), "$.content")).hasSize(minimo));
		MvcTestResult resposta = api.obter(token, uri);
		assertThat(resposta).hasStatus(HttpStatus.OK);
		return JsonPath.read(ApoioApi.corpo(resposta), "$.content");
	}

}
