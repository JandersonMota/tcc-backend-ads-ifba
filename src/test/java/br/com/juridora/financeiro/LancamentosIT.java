package br.com.juridora.financeiro;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;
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
 * HU25 – receitas e despesas avulsas pela API, com PostgreSQL real e a aplicação conectada como
 * {@code app_user} (RLS valendo), junto com as geradas por pagamento de conta (HU24).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LancamentosIT {

	private static final String RECEITAS = "/api/financeiro/receitas";

	private static final String DESPESAS = "/api/financeiro/despesas";

	private static final String HOJE = LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString();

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
	void registraReceitaEDespesaAvulsasEDetalha() {
		MvcTestResult receita = api.postar(proprietario, RECEITAS, """
				{"descricao": "  Venda de móveis ", "valor": "350.5", "data": "2026-11-15"}""");
		assertThat(receita).hasStatus(HttpStatus.CREATED);
		String id = campo(receita, "$.id");
		assertThat(receita.getResponse().getHeader(HttpHeaders.LOCATION)).endsWith(RECEITAS + "/" + id);
		assertThat(corpo(receita)).contains("\"valor\":350.50");
		assertThat(campo(receita, "$.descricao")).isEqualTo("Venda de móveis");
		assertThat(campo(receita, "$.origem")).isEqualTo("AVULSA");
		assertThat(JsonPath.<Object>read(corpo(receita), "$.pagamentoId")).isNull();
		assertThat(campo(receita, "$.criadoPor")).isEqualTo(escritorio.usuarioId().toString());
		assertThat(campo(api.obter(proprietario, RECEITAS + "/" + id), "$.data")).isEqualTo("2026-11-15");

		MvcTestResult despesa = api.registrarLancamento(proprietario, "despesas", "80", HOJE);
		assertThat(despesa).hasStatus(HttpStatus.CREATED);
		assertThat(campo(api.obter(proprietario, DESPESAS + "/" + campo(despesa, "$.id")), "$.origem"))
				.isEqualTo("AVULSA");
	}

	@Test
	void dadosInvalidosEDataFuturaRespondem400() {
		String amanha = LocalDate.parse(HOJE).plusDays(1).toString();

		assertThat(api.registrarLancamento(proprietario, "receitas", "0", HOJE)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.registrarLancamento(proprietario, "receitas", "1.001", HOJE))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.registrarLancamento(proprietario, "despesas", "1", amanha)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, DESPESAS, """
				{"descricao": " ", "valor": 1, "data": "%s"}""".formatted(HOJE))).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, DESPESAS, """
				{"descricao": "D", "valor": 1}""")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.obter(proprietario, RECEITAS + "?origem=OUTRA")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(ids(RECEITAS, "")).isEmpty();
		assertThat(ids(DESPESAS, "")).isEmpty();
	}

	@Test
	void editaEExcluiAAvulsa() {
		String despesa = DESPESAS + "/" + api.lancamento(proprietario, "despesas");

		MvcTestResult editada = api.alterar(proprietario, despesa, """
				{"descricao": "Papelaria", "valor": 95, "data": "2026-11-20"}""");
		assertThat(editada).hasStatus(HttpStatus.OK);
		assertThat(corpo(editada)).contains("\"valor\":95.00");
		assertThat(campo(editada, "$.data")).isEqualTo("2026-11-20");

		assertThat(api.excluir(proprietario, despesa)).hasStatus(HttpStatus.NO_CONTENT);
		MvcTestResult depois = api.obter(proprietario, despesa);
		assertThat(depois).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(depois, "$.type")).isEqualTo("/problemas/despesa-nao-encontrada");
	}

	@Test
	void geradaPorPagamentoApareceNaListaMasSoSaiPeloEstorno() {
		UUID conta = UUID.fromString(campo(api.registrarContaReceber(proprietario, api.cliente(proprietario), null,
				"500", HOJE), "$.id"));
		UUID pagamento = api.pagamento(proprietario, "contas-receber", conta);
		String avulsa = api.lancamento(proprietario, "receitas").toString();

		List<String> gerada = JsonPath.read(corpo(api.obter(proprietario, RECEITAS + "?origem=PAGAMENTO")),
				"$.content[*].id");
		assertThat(gerada).hasSize(1);
		String receita = RECEITAS + "/" + gerada.getFirst();
		MvcTestResult detalhe = api.obter(proprietario, receita);
		assertThat(campo(detalhe, "$.origem")).isEqualTo("PAGAMENTO");
		assertThat(campo(detalhe, "$.pagamentoId")).isEqualTo(pagamento.toString());
		assertThat(ids(RECEITAS, "?origem=AVULSA")).containsExactly(avulsa);
		assertThat(ids(RECEITAS, "")).hasSize(2);

		assertProblema(api.alterar(proprietario, receita, """
				{"descricao": "Outra", "valor": 1, "data": "%s"}""".formatted(HOJE)), "lancamento-de-pagamento");
		assertProblema(api.excluir(proprietario, receita), "lancamento-de-pagamento");

		assertThat(api.excluir(proprietario, "/api/financeiro/contas-receber/" + conta + "/pagamentos/" + pagamento))
				.hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.obter(proprietario, receita)).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void listaDaDataMaisRecenteEFiltraPorPeriodo() {
		String antiga = campo(api.registrarLancamento(proprietario, "despesas", "10", "2026-01-10"), "$.id");
		String meio = campo(api.registrarLancamento(proprietario, "despesas", "30", "2026-06-10"), "$.id");
		String recente = campo(api.registrarLancamento(proprietario, "despesas", "20", "2026-11-10"), "$.id");

		assertThat(ids(DESPESAS, "")).containsExactly(recente, meio, antiga);
		assertThat(ids(DESPESAS, "?dataDe=2026-06-01&dataAte=2026-11-10")).containsExactly(recente, meio);
		assertThat(ids(DESPESAS, "?sort=valor,asc")).containsExactly(antiga, recente, meio);
	}

	@Test
	void lancamentoDeOutroEscritorioNaoApareceEResponde404() {
		String outro = api.token(api.cadastrarEscritorio().email());
		String alheia = RECEITAS + "/" + api.lancamento(outro, "receitas");

		assertThat(ids(RECEITAS, "")).isEmpty();
		assertThat(api.obter(proprietario, alheia)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.alterar(proprietario, alheia, """
				{"descricao": "Invadida", "valor": 1, "data": "%s"}""".formatted(HOJE)))
				.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.excluir(proprietario, alheia)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(api.obter(outro, alheia), "$.descricao")).isEqualTo("Avulso");
	}

	@Test
	void cadaMudancaFicaNaAuditoria() {
		String id = campo(api.registrarLancamento(proprietario, "receitas", "50", HOJE), "$.id");
		String receita = RECEITAS + "/" + id;
		api.alterar(proprietario, receita, """
				{"descricao": "Avulso", "valor": 55, "data": "%s"}""".formatted(HOJE));
		api.excluir(proprietario, receita);

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=RECEITA&entidadeId=" + id, 3);

		assertThat(registros).extracting(registro -> registro.get("acao"))
				.containsExactly("RECEITA_EXCLUIDA", "RECEITA_ALTERADA", "RECEITA_REGISTRADA");
		assertThat(registros.get(2).get("depois")).isEqualTo(Map.of("descricao", "Avulso", "valor", "50.00",
				"data", HOJE));
		assertThat(registros.get(1).get("antes")).isEqualTo(Map.of("valor", "50.00"));
		assertThat(registros.get(1).get("depois")).isEqualTo(Map.of("valor", "55.00"));
	}

	// ---------------------------------------------------------------------- apoio

	private List<String> ids(String recurso, String consulta) {
		MvcTestResult lista = api.obter(proprietario, recurso + consulta);
		assertThat(lista).hasStatus(HttpStatus.OK);
		return JsonPath.read(corpo(lista), "$.content[*].id");
	}

	private static void assertProblema(MvcTestResult resposta, String tipo) {
		assertThat(resposta).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/" + tipo);
	}

}
