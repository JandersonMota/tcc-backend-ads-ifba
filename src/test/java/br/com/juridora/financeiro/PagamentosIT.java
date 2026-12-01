package br.com.juridora.financeiro;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static org.assertj.core.api.Assertions.assertThat;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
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
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * HU24 – pagamentos das contas pela API, com PostgreSQL real e a aplicação conectada como
 * {@code app_user} (RLS valendo): baixa parcial e total, receita e despesa geradas (RN19), estorno e
 * o que a conta com pagamento não pode mais fazer.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PagamentosIT {

	private static final String RECEBER = "/api/financeiro/contas-receber";

	private static final String PAGAR = "/api/financeiro/contas-pagar";

	private static final String HOJE = LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString();

	private static final String ONTEM = LocalDate.parse(HOJE).minusDays(1).toString();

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

	@Test
	void pagamentoParcialReduzOSaldoEOTotalQuitaAConta() {
		UUID conta = conta(RECEBER, "1000", "2020-01-10");

		MvcTestResult parcial = api.registrarPagamento(proprietario, "contas-receber", conta, "400.5", ONTEM);
		assertThat(parcial).hasStatus(HttpStatus.CREATED);
		String pagamento = campo(parcial, "$.id");
		assertThat(parcial.getResponse().getHeader(HttpHeaders.LOCATION))
				.endsWith(RECEBER + "/" + conta + "/pagamentos/" + pagamento);
		assertThat(corpo(parcial)).contains("\"valor\":400.50");
		assertThat(campo(parcial, "$.forma")).isEqualTo("PIX");
		assertThat(campo(parcial, "$.criadoPor")).isEqualTo(escritorio.usuarioId().toString());

		MvcTestResult aberta = api.obter(proprietario, RECEBER + "/" + conta);
		assertThat(campo(aberta, "$.status")).isEqualTo("ATRASADA");
		assertThat(corpo(aberta)).contains("\"valorPago\":400.50").contains("\"saldo\":599.50");

		assertThat(api.registrarPagamento(proprietario, "contas-receber", conta, "599.50", HOJE))
				.hasStatus(HttpStatus.CREATED);
		MvcTestResult paga = api.obter(proprietario, RECEBER + "/" + conta);
		assertThat(campo(paga, "$.status")).isEqualTo("PAGA");
		assertThat(corpo(paga)).contains("\"saldo\":0.00");
		List<String> datas = JsonPath.read(corpo(api.obter(proprietario, RECEBER + "/" + conta + "/pagamentos")),
				"$[*].data");
		assertThat(datas).containsExactly(ONTEM, HOJE);
		assertThat(ids(RECEBER, "?status=PAGA")).containsExactly(conta.toString());
	}

	@Test
	void recebimentoGeraReceitaEPagamentoGeraDespesa() {
		UUID aReceber = conta(RECEBER, "800", HOJE);
		UUID aPagar = conta(PAGAR, "300", HOJE);

		String recebimento = campo(api.registrarPagamento(proprietario, "contas-receber", aReceber, "800", HOJE),
				"$.id");
		String pagamento = campo(api.registrarPagamento(proprietario, "contas-pagar", aPagar, "120", HOJE), "$.id");

		assertThat(lancamento("receita", recebimento)).containsEntry("valor", new java.math.BigDecimal("800.00"))
				.containsEntry("descricao", "Parcela");
		assertThat(lancamento("despesa", pagamento)).containsEntry("valor", new java.math.BigDecimal("120.00"))
				.containsEntry("descricao", "Despesa");
		assertThat(lancamento("despesa", recebimento)).isNull();
	}

	@Test
	void pagamentoInvalidoOuAcimaDoSaldoERecusado() {
		UUID conta = conta(PAGAR, "100", HOJE);
		String amanha = LocalDate.parse(HOJE).plusDays(1).toString();

		assertThat(api.registrarPagamento(proprietario, "contas-pagar", conta, "0", HOJE))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.registrarPagamento(proprietario, "contas-pagar", conta, "1.001", HOJE))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.registrarPagamento(proprietario, "contas-pagar", conta, "1", amanha))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, PAGAR + "/" + conta + "/pagamentos", """
				{"data": "%s", "valor": 1, "forma": "CHEQUE"}""".formatted(HOJE))).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, PAGAR + "/" + conta + "/pagamentos", """
				{"data": "%s", "valor": 1}""".formatted(HOJE))).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.registrarPagamento(proprietario, "contas-pagar", conta, "60", HOJE))
				.hasStatus(HttpStatus.CREATED);
		MvcTestResult excedente = api.registrarPagamento(proprietario, "contas-pagar", conta, "40.01", HOJE);
		assertProblema(excedente, "pagamento-acima-do-saldo");
		assertThat(campo(excedente, "$.detail")).contains("R$ 40.00");
		assertThat(campo(api.obter(proprietario, PAGAR + "/" + conta), "$.status")).isEqualTo("ABERTA");
	}

	@Test
	void pagaOuCanceladaNaoRecebePagamento() {
		UUID paga = conta(RECEBER, "50", HOJE);
		api.registrarPagamento(proprietario, "contas-receber", paga, "50", HOJE);
		UUID cancelada = conta(RECEBER, "50", HOJE);
		api.acionar(proprietario, RECEBER + "/" + cancelada + "/cancelar");

		assertProblema(api.registrarPagamento(proprietario, "contas-receber", paga, "1", HOJE),
				"conta-nao-permite-pagamento");
		assertProblema(api.registrarPagamento(proprietario, "contas-receber", cancelada, "1", HOJE),
				"conta-nao-permite-pagamento");
		assertProblema(api.alterar(proprietario, RECEBER + "/" + paga, corpoDaConta(paga, "60")), "conta-nao-editavel");
	}

	@Test
	void contaComPagamentoNaoSaiNaoCancelaENaoBaixaOValorAbaixoDoPago() {
		UUID conta = conta(RECEBER, "1000", HOJE);
		api.registrarPagamento(proprietario, "contas-receber", conta, "400", HOJE);
		String rota = RECEBER + "/" + conta;

		assertProblema(api.excluir(proprietario, rota), "conta-com-pagamentos");
		assertProblema(api.acionar(proprietario, rota + "/cancelar"), "conta-com-pagamentos");
		assertProblema(api.alterar(proprietario, rota, corpoDaConta(conta, "399.99")), "conta-com-pagamentos");

		// Baixar o valor até o que foi pago quita a conta (RN20).
		MvcTestResult quitada = api.alterar(proprietario, rota, corpoDaConta(conta, "400"));
		assertThat(quitada).hasStatus(HttpStatus.OK);
		assertThat(campo(quitada, "$.status")).isEqualTo("PAGA");
	}

	@Test
	void estornoTiraOPagamentoEAReceitaEDevolveAContaAAberta() {
		UUID conta = conta(RECEBER, "100", HOJE);
		String pagamento = campo(api.registrarPagamento(proprietario, "contas-receber", conta, "100", HOJE), "$.id");
		String rota = RECEBER + "/" + conta;
		assertThat(campo(api.obter(proprietario, rota), "$.status")).isEqualTo("PAGA");

		assertThat(api.excluir(proprietario, rota + "/pagamentos/" + pagamento)).hasStatus(HttpStatus.NO_CONTENT);

		MvcTestResult aberta = api.obter(proprietario, rota);
		assertThat(campo(aberta, "$.status")).isEqualTo("ABERTA");
		assertThat(corpo(aberta)).contains("\"valorPago\":0.00");
		assertThat(lancamento("receita", pagamento)).isNull();
		assertThat(api.excluir(proprietario, rota + "/pagamentos/" + pagamento)).hasStatus(HttpStatus.NOT_FOUND);
		// Sem pagamentos, a conta sai.
		assertThat(api.excluir(proprietario, rota)).hasStatus(HttpStatus.NO_CONTENT);
	}

	@Test
	void pagamentoDeOutraContaOuDeOutroEscritorioResponde404() {
		UUID conta = conta(PAGAR, "100", HOJE);
		UUID outraConta = conta(PAGAR, "100", HOJE);
		String pagamentoDaOutra = campo(api.registrarPagamento(proprietario, "contas-pagar", outraConta, "10", HOJE),
				"$.id");
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID contaDoOutro = api.contaPagar(outro);
		UUID pagamentoDoOutro = api.pagamento(outro, "contas-pagar", contaDoOutro);

		assertThat(api.excluir(proprietario, PAGAR + "/" + conta + "/pagamentos/" + pagamentoDaOutra))
				.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.obter(proprietario, PAGAR + "/" + contaDoOutro + "/pagamentos"))
				.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.registrarPagamento(proprietario, "contas-pagar", contaDoOutro, "1", HOJE))
				.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.excluir(proprietario, PAGAR + "/" + contaDoOutro + "/pagamentos/" + pagamentoDoOutro))
				.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(api.obter(outro, PAGAR + "/" + contaDoOutro), "$.valorPago")).isNotNull();
	}

	@Test
	void pagamentoEEstornoFicamNaAuditoriaDaConta() {
		UUID conta = conta(RECEBER, "100", HOJE);
		String pagamento = campo(api.registrarPagamento(proprietario, "contas-receber", conta, "100", HOJE), "$.id");
		api.excluir(proprietario, RECEBER + "/" + conta + "/pagamentos/" + pagamento);
		UUID aPagar = conta(PAGAR, "100", HOJE);
		api.registrarPagamento(proprietario, "contas-pagar", aPagar, "30", HOJE);

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=CONTA_RECEBER&entidadeId=" + conta, 3);
		assertThat(registros).extracting(registro -> registro.get("acao")).containsExactly("RECEBIMENTO_ESTORNADO",
				"RECEBIMENTO_REGISTRADO", "CONTA_RECEBER_REGISTRADA");
		assertThat(registros.get(1).get("depois")).isEqualTo(Map.of("pagamentoId", pagamento, "data", HOJE,
				"valor", "100.00", "forma", "PIX", "statusDaConta", "PAGA"));
		assertThat(registros.get(0).get("antes")).isEqualTo(Map.of("pagamentoId", pagamento, "data", HOJE,
				"valor", "100.00", "forma", "PIX", "statusDaConta", "ABERTA"));
		assertThat(api.registrosDeAuditoria(proprietario, "entidade=CONTA_PAGAR&entidadeId=" + aPagar, 2))
				.extracting(registro -> registro.get("acao"))
				.containsExactly("PAGAMENTO_REGISTRADO", "CONTA_PAGAR_REGISTRADA");
	}

	// ---------------------------------------------------------------------- apoio

	/** Conta a receber (de um cliente novo) ou a pagar com o valor e o vencimento informados. */
	private UUID conta(String recurso, String valor, String vencimento) {
		MvcTestResult resposta = recurso.equals(RECEBER)
				? api.registrarContaReceber(proprietario, api.cliente(proprietario), null, valor, vencimento)
				: api.registrarContaPagar(proprietario, "Fornecedor", valor, vencimento);
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	private String corpoDaConta(UUID conta, String valor) {
		String cliente = campo(api.obter(proprietario, RECEBER + "/" + conta), "$.clienteId");
		return """
				{"clienteId": "%s", "descricao": "Parcela", "valor": %s, "vencimento": "%s"}"""
				.formatted(cliente, valor, HOJE);
	}

	/**
	 * A receita ou a despesa do pagamento, ou {@code null}. Lida como {@code app_user}, com o
	 * escritório definido na conexão (RLS), que é limpo depois para não vazar no pool.
	 */
	private Map<String, Object> lancamento(String tabela, String pagamentoId) {
		return jdbc.execute((ConnectionCallback<Map<String, Object>>) conexao -> {
			try (Statement comando = conexao.createStatement()) {
				comando.execute("SELECT set_config('app.tenant_id', '" + escritorio.escritorioId() + "', false)");
				try (PreparedStatement consulta = conexao.prepareStatement(
						"SELECT descricao, valor FROM " + tabela + " WHERE pagamento_id = ?::uuid")) {
					consulta.setString(1, pagamentoId);
					try (ResultSet linha = consulta.executeQuery()) {
						return linha.next() ? Map.of("descricao", linha.getString(1), "valor", linha.getBigDecimal(2))
								: null;
					}
				}
				finally {
					comando.execute("SELECT set_config('app.tenant_id', '', false)");
				}
			}
		});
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
