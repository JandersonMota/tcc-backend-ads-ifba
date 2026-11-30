package br.com.juridora.atividade;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.emailUnico;
import static org.assertj.core.api.Assertions.assertThat;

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
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * HU19 – delegação de atividade pela API, com PostgreSQL real e os grupos padrão: delegam o
 * Proprietário, o Gerente e o Advogado (permissão {@code ATIVIDADE_DELEGAR}); o Estagiário e o
 * Usuário recebem 403.
 */
@SpringBootTest(properties = "juridora.planos.free.usuarios-ativos=10")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DelegacaoIT {

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	Cadastro escritorio;

	String proprietario;

	UUID helena;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		escritorio = api.cadastrarEscritorio();
		proprietario = api.token(escritorio.email());
		helena = api.membro(proprietario, emailUnico(), "Advogado");
	}

	@Test
	void proprietarioGerenteEAdvogadoDelegamEstagiarioEUsuarioNao() {
		String gerente = tokenDoGrupo("Gerente");
		String advogado = tokenDoGrupo("Advogado");
		String estagiario = tokenDoGrupo("Estagiário");
		String usuario = tokenDoGrupo("Usuário");
		UUID atividade = api.atividade(proprietario);

		for (String quemDelega : List.of(proprietario, gerente, advogado)) {
			MvcTestResult delegada = api.delegar(quemDelega, atividade, helena);
			assertThat(delegada).hasStatus(HttpStatus.OK);
			assertThat(campo(delegada, "$.responsavelId")).isEqualTo(helena.toString());
			api.delegar(proprietario, atividade, escritorio.usuarioId());
		}
		for (String semPermissao : List.of(estagiario, usuario)) {
			MvcTestResult recusada = api.delegar(semPermissao, atividade, helena);
			assertThat(recusada).hasStatus(HttpStatus.FORBIDDEN);
			assertThat(campo(recusada, "$.type")).isEqualTo("/problemas/sem-permissao");
		}
		assertThat(campo(api.obter(proprietario, "/api/atividades/" + atividade), "$.responsavelId"))
				.isEqualTo(escritorio.usuarioId().toString());
	}

	@Test
	void delegaAQualquerUsuarioAtivoMantendoOStatus() {
		UUID estagiaria = api.membro(proprietario, emailUnico(), "Estagiário");
		UUID atividade = api.atividade(proprietario);

		MvcTestResult delegada = api.delegar(proprietario, atividade, estagiaria);

		assertThat(delegada).hasStatus(HttpStatus.OK);
		assertThat(campo(delegada, "$.responsavelId")).isEqualTo(estagiaria.toString());
		assertThat(campo(delegada, "$.status")).isEqualTo("A_FAZER");
		assertThat(campo(delegada, "$.criadaPor")).isEqualTo(escritorio.usuarioId().toString());
	}

	@Test
	void responsavelDesativadoDeOutroEscritorioOuInexistenteResponde422() {
		UUID saiu = api.membro(proprietario, emailUnico(), "Usuário");
		api.acionar(proprietario, "/api/usuarios/" + saiu + "/desativar");
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID deOutroEscritorio = api.membro(outro, emailUnico(), "Advogado");
		UUID atividade = api.atividade(proprietario);

		for (UUID recusado : List.of(saiu, deOutroEscritorio, UUID.randomUUID())) {
			MvcTestResult resposta = api.delegar(proprietario, atividade, recusado);
			assertThat(resposta).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
			assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/responsavel-nao-delegavel");
		}
		assertThat(api.delegar(proprietario, atividade, null)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(campo(api.obter(proprietario, "/api/atividades/" + atividade), "$.responsavelId"))
				.isEqualTo(escritorio.usuarioId().toString());
	}

	@Test
	void atividadeDeOutroEscritorioResponde404() {
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID alheia = api.atividade(outro);

		MvcTestResult resposta = api.delegar(proprietario, alheia, helena);

		assertThat(resposta).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/atividade-nao-encontrada");
	}

	@Test
	void delegacaoFicaNaAuditoriaSoQuandoMuda() {
		UUID atividade = api.atividade(proprietario);
		api.delegar(proprietario, atividade, helena);
		// Mesmo responsável: não gera registro.
		api.delegar(proprietario, atividade, helena);
		api.excluir(proprietario, "/api/atividades/" + atividade);

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=ATIVIDADE&entidadeId=" + atividade, 3);

		assertThat(registros).extracting(registro -> registro.get("acao"))
				.containsExactly("ATIVIDADE_EXCLUIDA", "ATIVIDADE_DELEGADA", "ATIVIDADE_CRIADA");
		assertThat(registros.get(1).get("antes"))
				.isEqualTo(Map.of("responsavelId", escritorio.usuarioId().toString()));
		assertThat(registros.get(1).get("depois")).isEqualTo(Map.of("responsavelId", helena.toString()));
		assertThat(registros.get(1).get("usuarioId")).isEqualTo(escritorio.usuarioId().toString());
	}

	private String tokenDoGrupo(String grupo) {
		String email = emailUnico();
		api.membro(proprietario, email, grupo);
		return api.token(email);
	}

}
