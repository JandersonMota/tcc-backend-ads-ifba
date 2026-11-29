package br.com.juridora.processo;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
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
 * HU16 – movimentações e linha do tempo do processo pela API, com PostgreSQL real e a aplicação
 * conectada como {@code app_user} (RLS valendo). Os processos de teste são de 2025.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MovimentacoesIT {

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

	@Test
	void linhaDoTempoDaDataMaisRecenteParaAMaisAntiga() {
		registrar("2025-08-15", "Petição protocolada");
		registrar("2025-08-20", "Sentença publicada");
		registrar("2025-08-18", "Conclusos para sentença");
		// Mesma data: a registrada por último vem antes.
		registrar("2025-08-20", "Intimação expedida");

		MvcTestResult linha = api.obter(proprietario, movimentacoes());

		assertThat(linha).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<String>>read(corpo(linha), "$.content[*].descricao")).containsExactly(
				"Intimação expedida", "Sentença publicada", "Conclusos para sentença", "Petição protocolada");
		assertThat(JsonPath.<List<String>>read(corpo(linha), "$.content[*].data"))
				.containsExactly("2025-08-20", "2025-08-20", "2025-08-18", "2025-08-15");
		assertThat(JsonPath.<Integer>read(corpo(linha), "$.page.totalElements")).isEqualTo(4);

		// Paginada, com ordem fixa: o sort pedido é ignorado.
		MvcTestResult segunda = api.obter(proprietario, movimentacoes() + "?page=1&size=3&sort=descricao,asc");
		assertThat(JsonPath.<List<String>>read(corpo(segunda), "$.content[*].descricao"))
				.containsExactly("Petição protocolada");
	}

	@Test
	void registraManualComQuemEQuandoEDetalha() {
		MvcTestResult criada = registrar("2025-08-20", "  Sentença publicada  ");

		assertThat(criada).hasStatus(HttpStatus.CREATED);
		String id = campo(criada, "$.id");
		assertThat(criada.getResponse().getHeader(HttpHeaders.LOCATION)).endsWith(movimentacoes() + "/" + id);
		assertThat(campo(criada, "$.descricao")).isEqualTo("Sentença publicada");
		assertThat(campo(criada, "$.origem")).isEqualTo("MANUAL");
		assertThat(campo(criada, "$.registradaPor")).isEqualTo(escritorio.usuarioId().toString());
		assertThat(campo(criada, "$.registradaEm")).isNotBlank();

		MvcTestResult detalhe = api.obter(proprietario, movimentacoes() + "/" + id);
		assertThat(detalhe).hasStatus(HttpStatus.OK);
		assertThat(campo(detalhe, "$.data")).isEqualTo("2025-08-20");
	}

	@Test
	void dataOuDescricaoInvalidaResponde400() {
		String amanha = LocalDate.now().plusDays(2).toString();

		assertThat(registrar(amanha, "Futura")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(registrar("2024-12-31", "Antes do ajuizamento")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(registrar("2025-13-01", "Mês inválido")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(registrar("2025-08-20", "   ")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(registrar("2025-08-20", "x".repeat(2001))).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, movimentacoes(), "{\"descricao\": \"Sem data\"}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(registrar("2025-08-20", "x".repeat(2000))).hasStatus(HttpStatus.CREATED);
		assertThat(JsonPath.<Integer>read(corpo(api.obter(proprietario, movimentacoes())), "$.page.totalElements"))
				.isEqualTo(1);
	}

	@Test
	void editaERemove() {
		String movimentacao = movimentacoes() + "/" + campo(registrar("2025-08-18", "Conclusos"), "$.id");

		MvcTestResult editada = api.alterar(proprietario, movimentacao, """
				{"data": "2025-08-19", "descricao": "Conclusos para sentença"}""");
		assertThat(editada).hasStatus(HttpStatus.OK);
		assertThat(campo(editada, "$.data")).isEqualTo("2025-08-19");
		assertThat(campo(editada, "$.descricao")).isEqualTo("Conclusos para sentença");
		assertThat(api.alterar(proprietario, movimentacao, """
				{"data": "2025-08-19", "descricao": "  "}""")).hasStatus(HttpStatus.BAD_REQUEST);

		assertThat(api.excluir(proprietario, movimentacao)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.obter(proprietario, movimentacao)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.excluir(proprietario, movimentacao)).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void soProcessoAtivoMexeNasMovimentacoesMasTodoStatusMostra() {
		String movimentacao = movimentacoes() + "/" + campo(registrar("2025-08-18", "Conclusos"), "$.id");

		for (String acao : List.of("suspender", "desativar")) {
			api.acionar(proprietario, "/api/processos/" + processo + "/" + acao);
			List<MvcTestResult> recusadas = List.of(registrar("2025-08-20", "Nova"),
					api.alterar(proprietario, movimentacao, """
							{"data": "2025-08-18", "descricao": "Editada"}"""),
					api.excluir(proprietario, movimentacao));
			assertThat(recusadas).allSatisfy(resposta -> {
				assertThat(resposta).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
				assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/processo-nao-ativo");
			});
			assertThat(api.obter(proprietario, movimentacoes())).hasStatus(HttpStatus.OK);
			assertThat(campo(api.obter(proprietario, movimentacao), "$.descricao")).isEqualTo("Conclusos");
		}

		api.acionar(proprietario, "/api/processos/" + processo + "/reativar");
		assertThat(registrar("2025-08-20", "Nova")).hasStatus(HttpStatus.CREATED);
	}

	@Test
	void movimentacaoDeOutroProcessoOuInexistenteResponde404() {
		UUID outroProcesso = api.processo(proprietario);
		UUID doOutro = api.movimentacao(proprietario, outroProcesso);

		for (String rota : List.of(movimentacoes() + "/" + doOutro, movimentacoes() + "/" + UUID.randomUUID())) {
			assertThat(api.obter(proprietario, rota)).hasStatus(HttpStatus.NOT_FOUND);
			MvcTestResult alterada = api.alterar(proprietario, rota, """
					{"data": "2025-08-18", "descricao": "Invadida"}""");
			assertThat(alterada).hasStatus(HttpStatus.NOT_FOUND);
			assertThat(campo(alterada, "$.type")).isEqualTo("/problemas/movimentacao-nao-encontrada");
			assertThat(api.excluir(proprietario, rota)).hasStatus(HttpStatus.NOT_FOUND);
		}
		assertThat(api.obter(proprietario, "/api/processos/" + UUID.randomUUID() + "/movimentacoes"))
				.hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void excluirOProcessoLevaAsMovimentacoes() {
		registrar("2025-08-18", "Conclusos");
		registrar("2025-08-20", "Sentença publicada");

		assertThat(api.excluir(proprietario, "/api/processos/" + processo)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.obter(proprietario, movimentacoes())).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void cadaMudancaFicaNaAuditoriaDoProcesso() {
		String id = campo(registrar("2025-08-18", "Conclusos"), "$.id");
		String movimentacao = movimentacoes() + "/" + id;
		api.alterar(proprietario, movimentacao, """
				{"data": "2025-08-18", "descricao": "Conclusos para sentença"}""");
		// Sem mudança: não gera registro.
		api.alterar(proprietario, movimentacao, """
				{"data": "2025-08-18", "descricao": "Conclusos para sentença"}""");
		api.excluir(proprietario, movimentacao);

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=PROCESSO&entidadeId=" + processo, 4);

		assertThat(registros).extracting(registro -> registro.get("acao")).containsExactly(
				"MOVIMENTACAO_REMOVIDA", "MOVIMENTACAO_ALTERADA", "MOVIMENTACAO_REGISTRADA", "PROCESSO_CADASTRADO");
		assertThat(registros.get(2).get("depois")).isEqualTo(Map.of("movimentacaoId", id, "data", "2025-08-18",
				"descricao", "Conclusos", "origem", "MANUAL"));
		assertThat(registros.get(1).get("antes")).isEqualTo(Map.of("movimentacaoId", id, "descricao", "Conclusos"));
		assertThat(registros.get(1).get("depois"))
				.isEqualTo(Map.of("movimentacaoId", id, "descricao", "Conclusos para sentença"));
		assertThat(registros.get(0).get("antes")).isEqualTo(Map.of("movimentacaoId", id, "data", "2025-08-18",
				"descricao", "Conclusos para sentença", "origem", "MANUAL"));
		assertThat(registros.get(0).get("depois")).isEqualTo(Map.of());
	}

	// ---------------------------------------------------------------------- apoio

	private MvcTestResult registrar(String data, String descricao) {
		return api.registrarMovimentacao(proprietario, processo, data, descricao);
	}

	private String movimentacoes() {
		return "/api/processos/" + processo + "/movimentacoes";
	}

}
