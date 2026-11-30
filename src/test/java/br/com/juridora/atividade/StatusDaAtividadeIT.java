package br.com.juridora.atividade;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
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
 * HU20 – mudança de status da atividade pela API (RN15), com PostgreSQL real: o fluxo inteiro, as
 * transições recusadas, quem pode (o responsável ou quem tem {@code ATIVIDADE_EDITAR}) e a
 * edição congelada da atividade concluída ou cancelada.
 */
@SpringBootTest(properties = "juridora.planos.free.usuarios-ativos=10")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class StatusDaAtividadeIT {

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
	void fluxoAFazerEmAndamentoConcluidaComReaberturaERetomada() {
		String atividade = nova();

		assertThat(status(acao(atividade, "iniciar"))).isEqualTo("EM_ANDAMENTO");
		assertThat(status(acao(atividade, "concluir"))).isEqualTo("CONCLUIDA");
		assertThat(status(acao(atividade, "reabrir"))).isEqualTo("REFAZER");
		assertThat(status(acao(atividade, "retomar"))).isEqualTo("EM_ANDAMENTO");
		assertThat(campo(api.obter(proprietario, atividade), "$.status")).isEqualTo("EM_ANDAMENTO");
	}

	@Test
	void desbloquearVoltaAoStatusAnteriorQueFicaVisivelNoBloqueio() {
		String atividade = nova();
		acao(atividade, "iniciar");

		MvcTestResult bloqueada = acao(atividade, "bloquear");
		assertThat(status(bloqueada)).isEqualTo("BLOQUEADA");
		assertThat(campo(bloqueada, "$.statusAnterior")).isEqualTo("EM_ANDAMENTO");

		MvcTestResult desbloqueada = acao(atividade, "desbloquear");
		assertThat(status(desbloqueada)).isEqualTo("EM_ANDAMENTO");
		assertThat(JsonPath.<Object>read(corpo(desbloqueada), "$.statusAnterior")).isNull();
	}

	@Test
	void canceladaEFinalETransicaoForaDoFluxoResponde422() {
		String atividade = nova();

		assertTransicaoInvalida(acao(atividade, "concluir"));
		assertTransicaoInvalida(acao(atividade, "desbloquear"));
		acao(atividade, "bloquear");
		assertThat(status(acao(atividade, "cancelar"))).isEqualTo("CANCELADA");
		for (String verbo : List.of("iniciar", "retomar", "reabrir", "desbloquear", "bloquear")) {
			assertTransicaoInvalida(acao(atividade, verbo));
		}
		// Repetir a ação de destino não é erro.
		assertThat(acao(atividade, "cancelar")).hasStatus(HttpStatus.OK);
	}

	@Test
	void concluidaOuCanceladaNaoEEditadaNemDelegadaMasEExcluida() {
		UUID helena = api.membro(proprietario, emailUnico(), "Advogado");
		String concluida = nova();
		acao(concluida, "iniciar");
		acao(concluida, "concluir");
		String cancelada = nova();
		acao(cancelada, "cancelar");

		for (String atividade : List.of(concluida, cancelada)) {
			MvcTestResult editada = api.alterar(proprietario, atividade, "{\"titulo\": \"Editada\"}");
			assertThat(editada).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
			assertThat(campo(editada, "$.type")).isEqualTo("/problemas/atividade-finalizada");
			assertThat(api.postar(proprietario, atividade + "/delegar", "{\"responsavelId\": \"" + helena + "\"}"))
					.hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		}
		acao(concluida, "reabrir");
		assertThat(api.alterar(proprietario, concluida, "{\"titulo\": \"Editada\"}")).hasStatus(HttpStatus.OK);
		assertThat(api.excluir(proprietario, cancelada)).hasStatus(HttpStatus.NO_CONTENT);
	}

	@Test
	void responsavelSemAPermissaoMudaOStatusDaPropriaAtividade() {
		String email = emailUnico();
		String nomeGrupo = "Leitura";
		api.grupoPersonalizado(proprietario, nomeGrupo, "ATIVIDADE_VISUALIZAR");
		UUID leitor = api.membro(proprietario, email, nomeGrupo);
		String tokenLeitor = api.token(email);
		String dele = nova();
		api.postar(proprietario, dele + "/delegar", "{\"responsavelId\": \"" + leitor + "\"}");
		String deOutro = nova();

		assertThat(status(api.acionar(tokenLeitor, dele + "/iniciar"))).isEqualTo("EM_ANDAMENTO");
		MvcTestResult alheia = api.acionar(tokenLeitor, deOutro + "/iniciar");
		assertThat(alheia).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(campo(alheia, "$.type")).isEqualTo("/problemas/sem-permissao");
		// Ser responsável não dá as outras permissões.
		assertThat(api.alterar(tokenLeitor, dele, "{\"titulo\": \"Editada\"}")).hasStatus(HttpStatus.FORBIDDEN);
	}

	@Test
	void quemTemAPermissaoMudaQualquerAtividadeDoEscritorio() {
		String email = emailUnico();
		api.membro(proprietario, email, "Usuário");
		String tokenUsuario = api.token(email);

		assertThat(status(api.acionar(tokenUsuario, nova() + "/iniciar"))).isEqualTo("EM_ANDAMENTO");
	}

	@Test
	void atividadeDeOutroEscritorioResponde404ComAPermissaoE403Sem() {
		String outro = api.token(api.cadastrarEscritorio().email());
		String alheia = "/api/atividades/" + api.atividade(outro);
		String email = emailUnico();
		api.grupoPersonalizado(proprietario, "Leitura", "ATIVIDADE_VISUALIZAR");
		api.membro(proprietario, email, "Leitura");

		MvcTestResult comPermissao = api.acionar(proprietario, alheia + "/iniciar");
		assertThat(comPermissao).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(comPermissao, "$.type")).isEqualTo("/problemas/atividade-nao-encontrada");
		assertThat(api.acionar(api.token(email), alheia + "/iniciar")).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(campo(api.obter(outro, alheia), "$.status")).isEqualTo("A_FAZER");
	}

	@Test
	void cadaMudancaFicaNaAuditoriaSoQuandoMuda() {
		String atividade = nova();
		String id = atividade.substring(atividade.lastIndexOf('/') + 1);
		acao(atividade, "iniciar");
		// Sem mudança: não gera registro.
		acao(atividade, "iniciar");
		acao(atividade, "bloquear");

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=ATIVIDADE&acao=ATIVIDADE_STATUS_ALTERADO&entidadeId=" + id, 2);

		assertThat(registros).hasSize(2);
		assertThat(registros.get(1).get("antes")).isEqualTo(Map.of("status", "A_FAZER"));
		assertThat(registros.get(1).get("depois")).isEqualTo(Map.of("status", "EM_ANDAMENTO", "acao", "iniciar"));
		assertThat(registros.get(0).get("depois")).isEqualTo(Map.of("status", "BLOQUEADA", "acao", "bloquear"));
	}

	// ---------------------------------------------------------------------- apoio

	private String nova() {
		return "/api/atividades/" + api.atividade(proprietario);
	}

	private MvcTestResult acao(String atividade, String verbo) {
		return api.acionar(proprietario, atividade + "/" + verbo);
	}

	private static String status(MvcTestResult resposta) {
		assertThat(resposta).hasStatus(HttpStatus.OK);
		return campo(resposta, "$.status");
	}

	private static void assertTransicaoInvalida(MvcTestResult resposta) {
		assertThat(resposta).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/transicao-de-status-invalida");
	}

}
