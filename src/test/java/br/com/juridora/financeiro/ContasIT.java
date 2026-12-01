package br.com.juridora.financeiro;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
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
 * HU23 – contas a receber e a pagar pela API, com PostgreSQL real e a aplicação conectada como
 * {@code app_user} (RLS valendo), e as regras novas do honorário e do cliente com contas.
 * Vencimentos em 2020 estão sempre atrasados; em 2099, sempre abertos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ContasIT {

	private static final String RECEBER = "/api/financeiro/contas-receber";

	private static final String PAGAR = "/api/financeiro/contas-pagar";

	private static final String PASSADO = "2020-01-10";

	private static final String FUTURO = "2099-12-31";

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
	void registraContasEDetalhaComOStatusComoOUsuarioVe() {
		UUID cliente = api.cliente(proprietario);

		MvcTestResult aReceber = api.postar(proprietario, RECEBER, """
				{"clienteId": "%s", "descricao": "  Consulta avulsa ", "valor": "450.5", "vencimento": "%s"}"""
				.formatted(cliente, FUTURO));
		assertThat(aReceber).hasStatus(HttpStatus.CREATED);
		String id = campo(aReceber, "$.id");
		assertThat(aReceber.getResponse().getHeader(HttpHeaders.LOCATION)).endsWith(RECEBER + "/" + id);
		assertThat(corpo(aReceber)).contains("\"valor\":450.50");
		assertThat(campo(aReceber, "$.descricao")).isEqualTo("Consulta avulsa");
		assertThat(campo(aReceber, "$.status")).isEqualTo("ABERTA");
		assertThat(JsonPath.<Object>read(corpo(aReceber), "$.honorarioId")).isNull();
		assertThat(campo(aReceber, "$.criadoPor")).isEqualTo(escritorio.usuarioId().toString());
		assertThat(campo(api.obter(proprietario, RECEBER + "/" + id), "$.vencimento")).isEqualTo(FUTURO);

		MvcTestResult aPagar = api.registrarContaPagar(proprietario, " Imobiliária ", "2300", PASSADO);
		assertThat(aPagar).hasStatus(HttpStatus.CREATED);
		assertThat(campo(aPagar, "$.fornecedor")).isEqualTo("Imobiliária");
		assertThat(campo(aPagar, "$.status")).isEqualTo("ATRASADA");
		assertThat(campo(api.obter(proprietario, PAGAR + "/" + campo(aPagar, "$.id")), "$.status"))
				.isEqualTo("ATRASADA");
	}

	@Test
	void dadosInvalidosRespondem400() {
		UUID cliente = api.cliente(proprietario);

		assertThat(api.registrarContaReceber(proprietario, null, null, "1", FUTURO)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.registrarContaReceber(proprietario, cliente, null, "0", FUTURO))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.registrarContaReceber(proprietario, cliente, null, "1.001", FUTURO))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.registrarContaReceber(proprietario, cliente, null, "1", "2026-02-30"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, RECEBER, """
				{"clienteId": "%s", "descricao": "D", "valor": 1}""".formatted(cliente)))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.registrarContaPagar(proprietario, " ", "1", FUTURO)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.registrarContaPagar(proprietario, "F", "-1", FUTURO)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.obter(proprietario, RECEBER + "?status=QUITADA")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(ids(RECEBER, "")).isEmpty();
		assertThat(ids(PAGAR, "")).isEmpty();
	}

	@Test
	void soClienteAtivoEHonorarioDoMesmoClienteEntram() {
		UUID desativado = api.cliente(proprietario);
		api.acionar(proprietario, "/api/clientes/" + desativado + "/desativar");
		UUID cliente = api.cliente(proprietario);
		UUID outroCliente = api.cliente(proprietario);
		UUID honorarioDoOutro = honorario(outroCliente, "1000");
		String outro = api.token(api.cadastrarEscritorio().email());

		assertProblema(api.registrarContaReceber(proprietario, desativado, null, "1", FUTURO),
				"cliente-nao-vinculavel");
		assertProblema(api.registrarContaReceber(proprietario, api.cliente(outro), null, "1", FUTURO),
				"cliente-nao-vinculavel");
		assertProblema(api.registrarContaReceber(proprietario, cliente, api.honorario(outro), "1", FUTURO),
				"honorario-nao-vinculavel");
		assertProblema(api.registrarContaReceber(proprietario, cliente, honorarioDoOutro, "1", FUTURO),
				"honorario-de-outro-cliente");
	}

	@Test
	void contasDoHonorarioSomamAteOValorTotal() {
		UUID cliente = api.cliente(proprietario);
		UUID honorario = honorario(cliente, "3000");
		String primeira = campo(api.registrarContaReceber(proprietario, cliente, honorario, "1000", FUTURO), "$.id");
		String segunda = campo(api.registrarContaReceber(proprietario, cliente, honorario, "2000", FUTURO), "$.id");

		MvcTestResult excedente = api.registrarContaReceber(proprietario, cliente, honorario, "0.01", FUTURO);
		assertProblema(excedente, "contas-excedem-honorario");
		assertThat(campo(excedente, "$.detail")).contains("R$ 0.00");
		// Editar a própria conta não conta duas vezes.
		assertThat(api.alterar(proprietario, RECEBER + "/" + segunda, """
				{"clienteId": "%s", "honorarioId": "%s", "descricao": "Parcela 2", "valor": 2000, "vencimento": "%s"}"""
				.formatted(cliente, honorario, FUTURO))).hasStatus(HttpStatus.OK);
		// Cancelada sai da soma.
		assertThat(campo(api.acionar(proprietario, RECEBER + "/" + primeira + "/cancelar"), "$.status"))
				.isEqualTo("CANCELADA");
		assertThat(api.registrarContaReceber(proprietario, cliente, honorario, "1000", FUTURO))
				.hasStatus(HttpStatus.CREATED);
		assertThat(ids(RECEBER, "?honorarioId=" + honorario)).hasSize(3);
	}

	@Test
	void honorarioComContasNaoSaiNemMudaDeClienteNemFicaAbaixoDaSoma() {
		UUID cliente = api.cliente(proprietario);
		UUID processo = api.processoCom(proprietario, cliente);
		UUID honorario = UUID.fromString(campo(api.registrarHonorario(proprietario, cliente, processo, "3000"),
				"$.id"));
		String conta = campo(api.registrarContaReceber(proprietario, cliente, honorario, "2000", FUTURO), "$.id");
		UUID outroCliente = api.cliente(proprietario);
		api.definirClientes(proprietario, processo, cliente, outroCliente);
		String rota = "/api/financeiro/honorarios/" + honorario;

		assertProblema(api.excluir(proprietario, rota), "honorario-com-contas");
		assertProblema(api.alterar(proprietario, rota, corpoDoHonorario(outroCliente, processo, "3000")),
				"honorario-com-contas");
		assertProblema(api.alterar(proprietario, rota, corpoDoHonorario(cliente, processo, "1999.99")),
				"honorario-abaixo-das-contas");
		assertThat(api.alterar(proprietario, rota, corpoDoHonorario(cliente, processo, "2000")))
				.hasStatus(HttpStatus.OK);

		// Sem as contas (mesmo canceladas contam), o honorário sai.
		api.acionar(proprietario, RECEBER + "/" + conta + "/cancelar");
		assertProblema(api.excluir(proprietario, rota), "honorario-com-contas");
		assertThat(api.excluir(proprietario, RECEBER + "/" + conta)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.excluir(proprietario, rota)).hasStatus(HttpStatus.NO_CONTENT);
	}

	@Test
	void canceladaNaoEEditadaECancelarDeNovoNaoMuda() {
		String conta = PAGAR + "/" + api.contaPagar(proprietario);

		assertThat(campo(api.acionar(proprietario, conta + "/cancelar"), "$.status")).isEqualTo("CANCELADA");
		assertThat(api.acionar(proprietario, conta + "/cancelar")).hasStatus(HttpStatus.OK);
		assertProblema(api.alterar(proprietario, conta, """
				{"fornecedor": "F", "descricao": "D", "valor": 1, "vencimento": "%s"}""".formatted(FUTURO)),
				"conta-nao-editavel");
		assertThat(api.excluir(proprietario, conta)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(campo(api.obter(proprietario, conta), "$.type")).isEqualTo("/problemas/conta-nao-encontrada");
	}

	@Test
	void listaPeloVencimentoEFiltraPorStatusPeriodoEVinculo() {
		UUID cliente = api.cliente(proprietario);
		UUID outroCliente = api.cliente(proprietario);
		String atrasada = campo(api.registrarContaReceber(proprietario, cliente, null, "100", PASSADO), "$.id");
		String distante = campo(api.registrarContaReceber(proprietario, cliente, null, "300", FUTURO), "$.id");
		String proxima = campo(api.registrarContaReceber(proprietario, outroCliente, null, "200", "2098-06-01"),
				"$.id");
		String cancelada = campo(api.registrarContaReceber(proprietario, cliente, null, "50", "2097-01-01"), "$.id");
		api.acionar(proprietario, RECEBER + "/" + cancelada + "/cancelar");

		assertThat(ids(RECEBER, "")).containsExactly(atrasada, cancelada, proxima, distante);
		assertThat(ids(RECEBER, "?status=ATRASADA")).containsExactly(atrasada);
		assertThat(ids(RECEBER, "?status=ABERTA")).containsExactly(proxima, distante);
		assertThat(ids(RECEBER, "?status=ABERTA&status=ATRASADA")).containsExactly(atrasada, proxima, distante);
		assertThat(ids(RECEBER, "?status=CANCELADA")).containsExactly(cancelada);
		assertThat(ids(RECEBER, "?vencimentoDe=2097-01-01&vencimentoAte=2098-06-01"))
				.containsExactly(cancelada, proxima);
		assertThat(ids(RECEBER, "?clienteId=" + outroCliente)).containsExactly(proxima);
		assertThat(ids(RECEBER, "?sort=valor,desc")).containsExactly(distante, proxima, atrasada, cancelada);

		String aluguel = campo(api.registrarContaPagar(proprietario, "Imobiliária Centro", "2300", FUTURO), "$.id");
		api.registrarContaPagar(proprietario, "Papelaria", "80", FUTURO);
		assertThat(ids(PAGAR, "?busca=imobili")).containsExactly(aluguel);
		assertThat(ids(PAGAR, "?busca=despesa")).hasSize(2);
	}

	@Test
	void clienteComContaAReceberNaoEExcluido() {
		UUID cliente = api.cliente(proprietario);
		String conta = RECEBER + "/" + campo(api.registrarContaReceber(proprietario, cliente, null, "1", FUTURO), "$.id");

		assertProblema(api.excluir(proprietario, "/api/clientes/" + cliente), "cliente-com-contas");
		assertThat(api.excluir(proprietario, conta)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.excluir(proprietario, "/api/clientes/" + cliente)).hasStatus(HttpStatus.NO_CONTENT);
	}

	@Test
	void contaDeOutroEscritorioNaoApareceEResponde404() {
		String outro = api.token(api.cadastrarEscritorio().email());
		String aReceber = RECEBER + "/" + api.contaReceber(outro);
		String aPagar = PAGAR + "/" + api.contaPagar(outro);

		assertThat(ids(RECEBER, "")).isEmpty();
		assertThat(ids(PAGAR, "")).isEmpty();
		assertThat(api.obter(proprietario, aReceber)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.acionar(proprietario, aPagar + "/cancelar")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.excluir(proprietario, aPagar)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(api.obter(outro, aPagar), "$.status")).isEqualTo("ABERTA");
	}

	@Test
	void cadaMudancaFicaNaAuditoria() {
		UUID cliente = api.cliente(proprietario);
		String id = campo(api.registrarContaReceber(proprietario, cliente, null, "500", FUTURO), "$.id");
		String conta = RECEBER + "/" + id;
		api.alterar(proprietario, conta, """
				{"clienteId": "%s", "descricao": "Parcela", "valor": 550, "vencimento": "%s"}"""
				.formatted(cliente, FUTURO));
		api.acionar(proprietario, conta + "/cancelar");
		api.excluir(proprietario, conta);
		String aPagar = campo(api.registrarContaPagar(proprietario, "Fornecedor", "80", FUTURO), "$.id");

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=CONTA_RECEBER&entidadeId=" + id, 4);
		assertThat(registros).extracting(registro -> registro.get("acao")).containsExactly("CONTA_RECEBER_EXCLUIDA",
				"CONTA_RECEBER_CANCELADA", "CONTA_RECEBER_ALTERADA", "CONTA_RECEBER_REGISTRADA");
		assertThat(registros.get(3).get("depois")).isEqualTo(Map.of("clienteId", cliente.toString(),
				"descricao", "Parcela", "valor", "500.00", "vencimento", FUTURO, "status", "ABERTA"));
		assertThat(registros.get(2).get("depois")).isEqualTo(Map.of("valor", "550.00"));
		assertThat(registros.get(1).get("antes")).isEqualTo(Map.of("status", "ABERTA"));
		assertThat(registros.get(1).get("depois")).isEqualTo(Map.of("status", "CANCELADA"));
		assertThat(api.registrosDeAuditoria(proprietario, "entidade=CONTA_PAGAR&entidadeId=" + aPagar, 1))
				.extracting(registro -> registro.get("acao")).containsExactly("CONTA_PAGAR_REGISTRADA");
	}

	// ---------------------------------------------------------------------- apoio

	/** Honorário fixo do cliente, num processo novo dele. */
	private UUID honorario(UUID cliente, String valor) {
		MvcTestResult resposta = api.registrarHonorario(proprietario, cliente, api.processoCom(proprietario, cliente),
				valor);
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	private static String corpoDoHonorario(UUID cliente, UUID processo, String valor) {
		return """
				{"clienteId": "%s", "processoId": "%s", "tipo": "FIXO", "valor": %s, "descricao": "Honorário"}"""
				.formatted(cliente, processo, valor);
	}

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
