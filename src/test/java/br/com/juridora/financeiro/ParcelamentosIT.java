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
 * HU31 (segunda parte) – parcelamento de contas a receber e a pagar, com PostgreSQL real e a
 * aplicação conectada como {@code app_user} (RLS valendo).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ParcelamentosIT {

	private static final String CONTAS_RECEBER = "/api/financeiro/contas-receber";

	private static final String CONTAS_PAGAR = "/api/financeiro/contas-pagar";

	private static final String PARCELAMENTOS_RECEBER = CONTAS_RECEBER + "/parcelamentos";

	private static final String PARCELAMENTOS_PAGAR = CONTAS_PAGAR + "/parcelamentos";

	private static final String HOJE = LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString();

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	String proprietario;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		proprietario = api.token(api.cadastrarEscritorio().email());
	}

	// CT171
	@Test
	void parcelaUmaContaAReceberComADiferencaNaPrimeiraEVencimentosMensais() {
		UUID cliente = api.cliente(proprietario);
		UUID categoria = api.categoria(proprietario, "RECEITA");
		UUID centro = api.centroCusto(proprietario);

		MvcTestResult resposta = api.postar(proprietario, PARCELAMENTOS_RECEBER, """
				{"clienteId": "%s", "descricao": " Honorários ", "valorTotal": 1000, "parcelas": 3,
				 "primeiroVencimento": "2027-01-31", "categoriaId": "%s", "centroCustoId": "%s"}"""
				.formatted(cliente, categoria, centro));

		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		String id = campo(resposta, "$.id");
		assertThat(resposta.getResponse().getHeader(HttpHeaders.LOCATION)).endsWith(PARCELAMENTOS_RECEBER + "/" + id);
		assertThat(campo(resposta, "$.descricao")).isEqualTo("Honorários");
		assertThat(campo(resposta, "$.valorTotal")).isEqualTo("1000.0");
		assertThat(JsonPath.<Integer>read(corpo(resposta), "$.quantidade")).isEqualTo(3);
		assertParcelas(resposta, id, cliente, categoria, centro);

		MvcTestResult detalhe = api.obter(proprietario, PARCELAMENTOS_RECEBER + "/" + id);
		assertThat(detalhe).hasStatus(HttpStatus.OK);
		assertParcelas(detalhe, id, cliente, categoria, centro);

		// Cada parcela é uma conta comum: aparece na lista, filtrada pelo parcelamento.
		api.registrarContaReceber(proprietario, cliente, null, "50", "2027-01-10");
		List<Integer> numeros = JsonPath.read(
				corpo(api.obter(proprietario, CONTAS_RECEBER + "?parcelamentoId=" + id)), "$.content[*].parcela");
		assertThat(numeros).containsExactly(1, 2, 3);
		List<Object> todas = JsonPath.read(corpo(api.obter(proprietario, CONTAS_RECEBER)), "$.content[*].parcela");
		assertThat(todas).hasSize(4).containsNull();

		// A auditoria guarda uma linha por parcela, com o parcelamento e o número.
		String primeira = JsonPath.read(corpo(detalhe), "$.parcelas[0].id");
		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=CONTA_RECEBER&entidadeId=" + primeira, 1);
		assertThat(registros.getFirst().get("acao")).isEqualTo("CONTA_RECEBER_REGISTRADA");
		assertThat(corpo(api.auditoria(proprietario, "entidade=CONTA_RECEBER&entidadeId=" + primeira)))
				.contains("\"parcelamentoId\":\"" + id + "\"").contains("\"parcela\":1");
	}

	private static void assertParcelas(MvcTestResult resposta, String id, UUID cliente, UUID categoria, UUID centro) {
		String json = corpo(resposta);
		assertThat(JsonPath.<List<Double>>read(json, "$.parcelas[*].valor")).containsExactly(333.34, 333.33, 333.33);
		assertThat(JsonPath.<List<String>>read(json, "$.parcelas[*].vencimento"))
				.containsExactly("2027-01-31", "2027-02-28", "2027-03-31");
		assertThat(JsonPath.<List<String>>read(json, "$.parcelas[*].descricao"))
				.containsExactly("Honorários (1/3)", "Honorários (2/3)", "Honorários (3/3)");
		assertThat(JsonPath.<List<Integer>>read(json, "$.parcelas[*].parcela")).containsExactly(1, 2, 3);
		assertThat(JsonPath.<List<String>>read(json, "$.parcelas[*].parcelamentoId")).containsOnly(id);
		assertThat(JsonPath.<List<String>>read(json, "$.parcelas[*].clienteId")).containsOnly(cliente.toString());
		assertThat(JsonPath.<List<String>>read(json, "$.parcelas[*].status")).containsOnly("ABERTA");
		assertThat(JsonPath.<List<String>>read(json, "$.parcelas[*].categoriaId")).containsOnly(categoria.toString());
		assertThat(JsonPath.<List<String>>read(json, "$.parcelas[*].centroCustoId")).containsOnly(centro.toString());
	}

	// CT172
	@Test
	void parcelasDoHonorarioSomamAteOValorDele() {
		UUID cliente = api.cliente(proprietario);
		MvcTestResult honorario = api.registrarHonorario(proprietario, cliente,
				api.processoCom(proprietario, cliente), "1500");
		UUID honorarioId = UUID.fromString(campo(honorario, "$.id"));

		MvcTestResult excede = api.parcelarReceber(proprietario, cliente, honorarioId, "1500.01", 3, "2027-01-10");
		assertThat(excede).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat(campo(excede, "$.type")).isEqualTo("/problemas/contas-excedem-honorario");

		MvcTestResult parcelado = api.parcelarReceber(proprietario, cliente, honorarioId, "1500", 3, "2027-01-10");
		assertThat(parcelado).hasStatus(HttpStatus.CREATED);
		assertThat(JsonPath.<List<String>>read(corpo(parcelado), "$.parcelas[*].honorarioId"))
				.containsOnly(honorarioId.toString());
		assertThat(api.registrarContaReceber(proprietario, cliente, honorarioId, "0.01", "2027-05-10"))
				.as("o honorário já está todo parcelado").hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat(campo(api.excluir(proprietario, "/api/financeiro/honorarios/" + honorarioId), "$.type"))
				.isEqualTo("/problemas/honorario-com-contas");

		MvcTestResult deOutroCliente = api.parcelarReceber(proprietario, api.cliente(proprietario), honorarioId,
				"100", 2, "2027-01-10");
		assertThat(deOutroCliente).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
	}

	// CT172
	@Test
	void recusaParcelamentoInvalido() {
		UUID cliente = api.cliente(proprietario);
		assertThat(api.parcelarReceber(proprietario, cliente, null, "100", 1, "2027-01-10"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.parcelarReceber(proprietario, cliente, null, "100", 121, "2027-01-10"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		MvcTestResult centavos = api.parcelarReceber(proprietario, cliente, null, "0.02", 3, "2027-01-10");
		assertThat(centavos).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(campo(centavos, "$.detail")).isEqualTo("O valor total não dá ao menos R$ 0.01 por parcela.");
		assertThat(api.parcelarReceber(proprietario, cliente, null, "100.001", 2, "2027-01-10"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, PARCELAMENTOS_RECEBER, """
				{"clienteId": "%s", "descricao": "Honorários", "valorTotal": 100, "primeiroVencimento": "2027-01-10"}"""
				.formatted(cliente))).as("sem a quantidade").hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, PARCELAMENTOS_RECEBER, """
				{"clienteId": "%s", "descricao": "%s", "valorTotal": 100, "parcelas": 2,
				 "primeiroVencimento": "2027-01-10"}""".formatted(cliente, "x".repeat(491))))
				.hasStatus(HttpStatus.BAD_REQUEST);

		MvcTestResult deDespesa = api.postar(proprietario, PARCELAMENTOS_RECEBER, """
				{"clienteId": "%s", "descricao": "Honorários", "valorTotal": 100, "parcelas": 2,
				 "primeiroVencimento": "2027-01-10", "categoriaId": "%s"}"""
				.formatted(cliente, api.categoria(proprietario, "DESPESA")));
		assertThat(deDespesa).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat(campo(deDespesa, "$.type")).isEqualTo("/problemas/categoria-nao-vinculavel");

		api.acionar(proprietario, "/api/clientes/" + cliente + "/desativar");
		MvcTestResult desativado = api.parcelarReceber(proprietario, cliente, null, "100", 2, "2027-01-10");
		assertThat(desativado).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat(campo(desativado, "$.type")).isEqualTo("/problemas/cliente-nao-vinculavel");

		List<Object> contas = JsonPath.read(corpo(api.obter(proprietario, CONTAS_RECEBER)), "$.content");
		assertThat(contas).as("nada foi gravado").isEmpty();
	}

	// CT173
	@Test
	void parcelaEEditadaCanceladaEPagaSozinhaMasSoSaiComOParcelamento() {
		UUID cliente = api.cliente(proprietario);
		MvcTestResult parcelado = api.parcelarReceber(proprietario, cliente, null, "300", 3, "2027-01-10");
		String id = campo(parcelado, "$.id");
		List<String> parcelas = JsonPath.read(corpo(parcelado), "$.parcelas[*].id");
		String primeira = CONTAS_RECEBER + "/" + parcelas.get(0);
		String segunda = CONTAS_RECEBER + "/" + parcelas.get(1);

		MvcTestResult editada = api.alterar(proprietario, segunda, """
				{"clienteId": "%s", "descricao": "Honorários (2/3)", "valor": 150, "vencimento": "2027-02-20"}"""
				.formatted(cliente));
		assertThat(editada).hasStatus(HttpStatus.OK);
		assertThat(campo(editada, "$.parcela")).isEqualTo("2");
		assertThat(campo(editada, "$.parcelamentoId")).isEqualTo(id);

		MvcTestResult outroCliente = api.alterar(proprietario, segunda, """
				{"clienteId": "%s", "descricao": "Honorários (2/3)", "valor": 150, "vencimento": "2027-02-20"}"""
				.formatted(api.cliente(proprietario)));
		assertThat(outroCliente).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat(campo(outroCliente, "$.type")).isEqualTo("/problemas/parcela-de-parcelamento");

		MvcTestResult sozinha = api.excluir(proprietario, segunda);
		assertThat(sozinha).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat(campo(sozinha, "$.type")).isEqualTo("/problemas/parcela-de-parcelamento");

		assertThat(api.acionar(proprietario, CONTAS_RECEBER + "/" + parcelas.get(2) + "/cancelar"))
				.hasStatus(HttpStatus.OK);
		UUID pagamento = api.pagamento(proprietario, "contas-receber", UUID.fromString(parcelas.get(0)));

		MvcTestResult comPagamento = api.excluir(proprietario, PARCELAMENTOS_RECEBER + "/" + id);
		assertThat(comPagamento).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat(campo(comPagamento, "$.type")).isEqualTo("/problemas/conta-com-pagamentos");

		MvcTestResult detalhe = api.obter(proprietario, PARCELAMENTOS_RECEBER + "/" + id);
		assertThat(JsonPath.<List<String>>read(corpo(detalhe), "$.parcelas[*].status"))
				.as("a primeira recebeu o valor inteiro").containsExactly("PAGA", "ABERTA", "CANCELADA");
		assertThat(JsonPath.<List<Double>>read(corpo(detalhe), "$.parcelas[*].valorPago"))
				.containsExactly(100.0, 0.0, 0.0);
		assertThat(campo(detalhe, "$.valorTotal")).as("o informado ao parcelar").isEqualTo("300.0");

		assertThat(api.excluir(proprietario, primeira + "/pagamentos/" + pagamento)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.excluir(proprietario, PARCELAMENTOS_RECEBER + "/" + id)).hasStatus(HttpStatus.NO_CONTENT);

		MvcTestResult excluido = api.obter(proprietario, PARCELAMENTOS_RECEBER + "/" + id);
		assertThat(excluido).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(excluido, "$.type")).isEqualTo("/problemas/parcelamento-nao-encontrado");
		for (String parcela : parcelas) {
			assertThat(api.obter(proprietario, CONTAS_RECEBER + "/" + parcela)).hasStatus(HttpStatus.NOT_FOUND);
		}
		api.registrosDeAuditoria(proprietario, "acao=CONTA_RECEBER_EXCLUIDA&entidadeId=" + parcelas.get(2), 1);
		assertThat(api.excluir(proprietario, "/api/clientes/" + cliente)).as("o cliente ficou sem contas")
				.hasStatus(HttpStatus.NO_CONTENT);
	}

	// CT174
	@Test
	void parcelaContaAPagarESoAchaOParcelamentoNoTipoDele() {
		UUID categoria = api.categoria(proprietario, "DESPESA");
		MvcTestResult resposta = api.postar(proprietario, PARCELAMENTOS_PAGAR, """
				{"fornecedor": " Papelaria ", "descricao": "Computadores", "valorTotal": 8000, "parcelas": 10,
				 "primeiroVencimento": "2027-01-05", "categoriaId": "%s"}""".formatted(categoria));

		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		String id = campo(resposta, "$.id");
		String json = corpo(resposta);
		assertThat(JsonPath.<List<Double>>read(json, "$.parcelas[*].valor")).hasSize(10).containsOnly(800.0);
		assertThat(JsonPath.<List<String>>read(json, "$.parcelas[*].fornecedor")).containsOnly("Papelaria");
		assertThat(JsonPath.<String>read(json, "$.parcelas[9].vencimento")).isEqualTo("2027-10-05");
		assertThat(JsonPath.<String>read(json, "$.parcelas[9].descricao")).isEqualTo("Computadores (10/10)");
		assertThat(JsonPath.<List<String>>read(json, "$.parcelas[*].categoriaId")).containsOnly(categoria.toString());

		assertThat(api.obter(proprietario, PARCELAMENTOS_PAGAR + "/" + id)).hasStatus(HttpStatus.OK);
		assertThat(api.obter(proprietario, PARCELAMENTOS_RECEBER + "/" + id)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.excluir(proprietario, PARCELAMENTOS_RECEBER + "/" + id)).hasStatus(HttpStatus.NOT_FOUND);
		List<Object> doParcelamento = JsonPath.read(
				corpo(api.obter(proprietario, CONTAS_PAGAR + "?parcelamentoId=" + id + "&size=50")), "$.content");
		assertThat(doParcelamento).hasSize(10);

		// Pago e estornado, sai inteiro.
		String primeira = JsonPath.read(json, "$.parcelas[0].id");
		assertThat(api.registrarPagamento(proprietario, "contas-pagar", UUID.fromString(primeira), "800", HOJE))
				.hasStatus(HttpStatus.CREATED);
		assertThat(campo(api.obter(proprietario, CONTAS_PAGAR + "/" + primeira), "$.status")).isEqualTo("PAGA");
		assertThat(api.excluir(proprietario, PARCELAMENTOS_PAGAR + "/" + id))
				.hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);

		// Outro escritório não vê o parcelamento.
		String outro = api.token(api.cadastrarEscritorio().email());
		assertThat(api.obter(outro, PARCELAMENTOS_PAGAR + "/" + id)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.excluir(outro, PARCELAMENTOS_PAGAR + "/" + id)).hasStatus(HttpStatus.NOT_FOUND);
	}

}
