package br.com.juridora.painel;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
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
 * HU26 – dashboard pela API, com PostgreSQL real e a aplicação conectada como {@code app_user}
 * (RLS valendo): indicadores jurídicos, financeiros do período, bloco financeiro só com a
 * permissão e nada de outro escritório.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PainelIT {

	private static final String PAINEL = "/api/painel";

	private static final LocalDate HOJE = LocalDate.now(ZoneId.of("America/Sao_Paulo"));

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
	void escritorioNovoMostraTudoZerado() {
		MvcTestResult painel = api.obter(proprietario, PAINEL);

		assertThat(painel).hasStatus(HttpStatus.OK);
		assertThat(campo(painel, "$.hoje")).isEqualTo(HOJE.toString());
		assertThat(numero(painel, "$.clientes.ativos")).isZero();
		assertThat(numero(painel, "$.processos.ativos")).isZero();
		assertThat(numero(painel, "$.atividades.pendentes")).isZero();
		assertThat(JsonPath.<List<?>>read(corpo(painel), "$.atividades.minhas")).isEmpty();
		assertThat(corpo(painel)).contains("\"receitas\":0.00", "\"despesas\":0.00", "\"saldo\":0.00");
		assertThat(campo(painel, "$.financeiro.periodo.de")).isEqualTo(HOJE.withDayOfMonth(1).toString());
		assertThat(campo(painel, "$.financeiro.periodo.ate"))
				.isEqualTo(HOJE.withDayOfMonth(HOJE.lengthOfMonth()).toString());
	}

	@Test
	void mostraClientesProcessosEAtividades() {
		api.cliente(proprietario);
		UUID desativado = api.cliente(proprietario);
		assertThat(api.acionar(proprietario, "/api/clientes/" + desativado + "/desativar")).hasStatus2xxSuccessful();
		api.processo(proprietario);
		UUID suspenso = api.processo(proprietario);
		assertThat(api.acionar(proprietario, "/api/processos/" + suspenso + "/suspender")).hasStatus2xxSuccessful();

		UUID semPrazo = atividade(proprietario, "Sem prazo", null);
		UUID proxima = atividade(proprietario, "Próxima", HOJE.plusDays(3));
		UUID vencida = atividade(proprietario, "Vencida", HOJE.minusDays(2));
		UUID distante = atividade(proprietario, "Distante", HOJE.plusDays(30));
		UUID cancelada = atividade(proprietario, "Cancelada", HOJE);
		assertThat(api.acionar(proprietario, "/api/atividades/" + cancelada + "/cancelar")).hasStatus(HttpStatus.OK);
		UUID colega = api.membro(proprietario, ApoioApi.emailUnico(), "Advogado");
		UUID delegada = atividade(proprietario, "Delegada", HOJE.plusDays(1));
		assertThat(api.delegar(proprietario, delegada, colega)).hasStatus(HttpStatus.OK);

		MvcTestResult painel = api.obter(proprietario, PAINEL);

		assertThat(numero(painel, "$.clientes.ativos")).isEqualTo(1);
		assertThat(numero(painel, "$.processos.ativos")).isEqualTo(1);
		assertThat(numero(painel, "$.processos.suspensos")).isEqualTo(1);
		assertThat(numero(painel, "$.atividades.pendentes")).isEqualTo(5);
		assertThat(numero(painel, "$.atividades.minhasPendentes")).isEqualTo(4);
		assertThat(numero(painel, "$.atividades.prazos.vencidos")).isEqualTo(1);
		assertThat(numero(painel, "$.atividades.prazos.proximos")).isEqualTo(2);
		assertThat(campo(painel, "$.atividades.prazos.ate")).isEqualTo(HOJE.plusDays(7).toString());
		// Minhas: prazo mais próximo primeiro, sem prazo no fim.
		assertThat(JsonPath.<List<String>>read(corpo(painel), "$.atividades.minhas[*].id")).containsExactly(
				vencida.toString(), proxima.toString(), distante.toString(), semPrazo.toString());
		assertThat(JsonPath.<List<Boolean>>read(corpo(painel), "$.atividades.minhas[*].atrasada"))
				.containsExactly(true, false, false, false);
	}

	@Test
	void mostraOFinanceiroDoPeriodoEOQueFaltaReceberEPagar() {
		UUID cliente = cadastrarCliente("Maria Souza");
		LocalDate mesPassado = HOJE.withDayOfMonth(1).minusDays(1);
		api.lancamento(proprietario, "receitas");
		assertThat(api.registrarLancamento(proprietario, "receitas", "999", mesPassado.toString()))
				.hasStatus(HttpStatus.CREATED);
		assertThat(api.registrarLancamento(proprietario, "despesas", "30", HOJE.toString()))
				.hasStatus(HttpStatus.CREATED);
		// A receber: atrasada com R$ 100 recebidos (vira receita) e uma distante; a cancelada não conta.
		UUID atrasada = contaReceber(cliente, "500", HOJE.minusDays(10));
		api.pagamento(proprietario, "contas-receber", atrasada);
		contaReceber(cliente, "300", HOJE.plusDays(30));
		UUID cancelada = contaReceber(cliente, "1000", HOJE);
		assertThat(api.acionar(proprietario, "/api/financeiro/contas-receber/" + cancelada + "/cancelar"))
				.hasStatus(HttpStatus.OK);
		// A pagar: uma vencendo e uma quitada (vira despesa e sai das abertas).
		UUID vencendo = contaPagar("200", HOJE.plusDays(3));
		UUID quitada = contaPagar("80", HOJE);
		assertThat(api.registrarPagamento(proprietario, "contas-pagar", quitada, "80", HOJE.toString()))
				.hasStatus(HttpStatus.CREATED);

		MvcTestResult painel = api.obter(proprietario, PAINEL);

		assertThat(painel).hasStatus(HttpStatus.OK);
		String json = corpo(painel);
		assertThat(json).contains("\"receitas\":150.00", "\"despesas\":110.00", "\"saldo\":40.00");
		assertThat(json).contains("\"aReceber\":{\"contas\":2,\"emAberto\":700.00,\"atrasadas\":1,\"atrasado\":400.00}");
		assertThat(json).contains("\"aPagar\":{\"contas\":1,\"emAberto\":200.00,\"atrasadas\":0,\"atrasado\":0.00}");
		assertThat(JsonPath.<List<String>>read(json, "$.financeiro.contasPendentes[*].id"))
				.containsExactly(atrasada.toString(), vencendo.toString());
		assertThat(campo(painel, "$.financeiro.contasPendentes[0].cliente")).isEqualTo("Maria Souza");
		assertThat(campo(painel, "$.financeiro.contasPendentes[0].tipo")).isEqualTo("RECEBER");
		assertThat(json).contains("\"saldo\":400.00", "\"atrasada\":true");
		assertThat(campo(painel, "$.financeiro.contasPendentes[1].fornecedor")).isEqualTo("Fornecedor");

		MvcTestResult mesAnterior = api.obter(proprietario, PAINEL + "?dataDe=" + mesPassado.withDayOfMonth(1)
				+ "&dataAte=" + mesPassado);
		assertThat(corpo(mesAnterior)).contains("\"receitas\":999.00", "\"despesas\":0.00", "\"saldo\":999.00");
		// Os saldos em aberto não dependem do período.
		assertThat(corpo(mesAnterior)).contains("\"emAberto\":700.00");
	}

	@Test
	void periodoInvalidoResponde400() {
		assertThat(api.obter(proprietario, PAINEL + "?dataDe=2026-02-01&dataAte=2026-01-31"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.obter(proprietario, PAINEL + "?dataDe=ontem")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void semFinanceiroVisualizarOBlocoFinanceiroNaoVem() {
		api.lancamento(proprietario, "receitas");
		String advogado = api.token(emailDoMembro("Advogado"));

		MvcTestResult painel = api.obter(advogado, PAINEL);

		assertThat(painel).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<Object>read(corpo(painel), "$.financeiro")).isNull();
		assertThat(corpo(painel)).doesNotContain("receitas");
		assertThat(numero(painel, "$.atividades.pendentes")).isZero();
	}

	@Test
	void naoMostraNadaDeOutroEscritorio() {
		Cadastro outro = api.cadastrarEscritorio();
		String tokenOutro = api.token(outro.email());
		api.cliente(tokenOutro);
		api.processo(tokenOutro);
		api.atividade(tokenOutro);
		api.lancamento(tokenOutro, "receitas");
		api.contaPagar(tokenOutro);

		MvcTestResult painel = api.obter(proprietario, PAINEL);

		assertThat(numero(painel, "$.clientes.ativos")).isZero();
		assertThat(numero(painel, "$.processos.ativos")).isZero();
		assertThat(numero(painel, "$.atividades.pendentes")).isZero();
		assertThat(corpo(painel)).contains("\"receitas\":0.00", "\"aPagar\":{\"contas\":0,\"emAberto\":0.00");
		assertThat(JsonPath.<List<?>>read(corpo(painel), "$.financeiro.contasPendentes")).isEmpty();
	}

	// ------------------------------------------------------------------ apoio

	private UUID atividade(String token, String titulo, LocalDate prazo) {
		MvcTestResult resposta = api.postar(token, "/api/atividades", """
				{"titulo": "%s", "prazo": %s}""".formatted(titulo, prazo == null ? "null" : "\"" + prazo + "\""));
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	private UUID cadastrarCliente(String nome) {
		MvcTestResult resposta = api.cadastrarCliente(proprietario, nome, ApoioApi.cpf());
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	private UUID contaReceber(UUID cliente, String valor, LocalDate vencimento) {
		MvcTestResult resposta = api.registrarContaReceber(proprietario, cliente, null, valor, vencimento.toString());
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	private UUID contaPagar(String valor, LocalDate vencimento) {
		MvcTestResult resposta = api.registrarContaPagar(proprietario, "Fornecedor", valor, vencimento.toString());
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	private String emailDoMembro(String grupo) {
		String email = ApoioApi.emailUnico();
		api.membro(proprietario, email, grupo);
		return email;
	}

	private static long numero(MvcTestResult resposta, String caminho) {
		return JsonPath.<Number>read(corpo(resposta), caminho).longValue();
	}

}
