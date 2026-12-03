package br.com.juridora.financeiro;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static org.assertj.core.api.Assertions.assertThat;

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
 * HU31 (terceira parte) – contratos com clientes e os honorários ligados a eles, com PostgreSQL real
 * e a aplicação conectada como {@code app_user} (RLS valendo).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ContratosIT {

	private static final String CONTRATOS = "/api/financeiro/contratos";

	private static final String HONORARIOS = "/api/financeiro/honorarios";

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	String proprietario;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		proprietario = api.token(api.cadastrarEscritorio().email());
	}

	// CT175
	@Test
	void registraContratoVigenteComProcessoEAudita() {
		UUID cliente = api.cliente(proprietario);
		UUID processo = api.processoCom(proprietario, cliente);

		MvcTestResult resposta = api.postar(proprietario, CONTRATOS, """
				{"clienteId": "%s", "processoId": "%s", "objeto": " Ação trabalhista ", "valor": 12000,
				 "inicio": "2026-01-01", "fim": "2099-12-31"}""".formatted(cliente, processo));

		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		String id = campo(resposta, "$.id");
		assertThat(resposta.getResponse().getHeader(HttpHeaders.LOCATION)).endsWith(CONTRATOS + "/" + id);
		assertThat(campo(resposta, "$.objeto")).isEqualTo("Ação trabalhista");
		assertThat(campo(resposta, "$.status")).isEqualTo("VIGENTE");
		assertThat(campo(resposta, "$.vencido")).isEqualTo("false");
		assertThat(campo(resposta, "$.valor")).isEqualTo("12000.0");
		assertThat(campo(resposta, "$.valorHonorarios")).isEqualTo("0.0");
		assertThat(campo(resposta, "$.valorDisponivel")).isEqualTo("12000.0");
		assertThat(campo(api.obter(proprietario, CONTRATOS + "/" + id), "$.processoId")).isEqualTo(processo.toString());

		api.contrato(proprietario);
		List<String> doCliente = JsonPath.read(
				corpo(api.obter(proprietario, CONTRATOS + "?clienteId=" + cliente)), "$.content[*].id");
		assertThat(doCliente).containsExactly(id);
		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario, CONTRATOS + "?processoId=" + processo)),
				"$.content[*].id")).containsExactly(id);
		assertThat(JsonPath.<Integer>read(corpo(api.obter(proprietario, CONTRATOS)), "$.page.totalElements"))
				.isEqualTo(2);

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=CONTRATO&entidadeId=" + id, 1);
		assertThat(registros.getFirst().get("acao")).isEqualTo("CONTRATO_REGISTRADO");

		// Vínculos e dados inválidos.
		MvcTestResult invertido = api.registrarContrato(proprietario, cliente, null, "100", "2026-02-01", "2026-01-31");
		assertThat(invertido).hasStatus(HttpStatus.BAD_REQUEST);
		MvcTestResult foraDoProcesso = api.registrarContrato(proprietario, api.cliente(proprietario), processo, "100",
				"2026-01-01", null);
		assertThat(campo(foraDoProcesso, "$.type")).isEqualTo("/problemas/cliente-fora-do-processo");
		UUID desativado = api.cliente(proprietario);
		assertThat(api.acionar(proprietario, "/api/clientes/" + desativado + "/desativar")).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(campo(api.registrarContrato(proprietario, desativado, null, "100", "2026-01-01", null), "$.type"))
				.isEqualTo("/problemas/cliente-nao-vinculavel");
	}

	// CT176
	@Test
	void honorariosDoContratoSomamAteOValorEMesmoCliente() {
		UUID cliente = api.cliente(proprietario);
		UUID processo = api.processoCom(proprietario, cliente);
		UUID contrato = UUID.fromString(campo(
				api.registrarContrato(proprietario, cliente, processo, "3000", "2026-01-01", null), "$.id"));

		MvcTestResult primeiro = api.registrarHonorarioNoContrato(proprietario, cliente, processo, "2000", contrato);
		assertThat(primeiro).hasStatus(HttpStatus.CREATED);
		assertThat(campo(primeiro, "$.contratoId")).isEqualTo(contrato.toString());

		MvcTestResult excede = api.registrarHonorarioNoContrato(proprietario, cliente, processo, "1000.01", contrato);
		assertThat(excede).hasStatus(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat(campo(excede, "$.type")).isEqualTo("/problemas/honorarios-excedem-contrato");
		assertThat(api.registrarHonorarioNoContrato(proprietario, cliente, processo, "1000", contrato))
				.hasStatus(HttpStatus.CREATED);

		UUID outroCliente = api.cliente(proprietario);
		MvcTestResult deOutroCliente = api.registrarHonorarioNoContrato(proprietario, outroCliente,
				api.processoCom(proprietario, outroCliente), "1", contrato);
		assertThat(campo(deOutroCliente, "$.type")).isEqualTo("/problemas/honorario-fora-do-contrato");
		MvcTestResult deOutroProcesso = api.registrarHonorarioNoContrato(proprietario, cliente,
				api.processoCom(proprietario, cliente), "1", contrato);
		assertThat(campo(deOutroProcesso, "$.type")).isEqualTo("/problemas/honorario-fora-do-contrato");
		assertThat(campo(api.registrarHonorarioNoContrato(proprietario, cliente, processo, "1", UUID.randomUUID()),
				"$.type")).isEqualTo("/problemas/contrato-nao-vinculavel");

		MvcTestResult detalhe = api.obter(proprietario, CONTRATOS + "/" + contrato);
		assertThat(campo(detalhe, "$.valorHonorarios")).isEqualTo("3000.0");
		assertThat(campo(detalhe, "$.valorDisponivel")).isEqualTo("0.0");
		assertThat(JsonPath.<Double>read(corpo(api.obter(proprietario, CONTRATOS + "?clienteId=" + cliente)),
				"$.content[0].valorHonorarios")).isEqualTo(3000.0);
		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario, HONORARIOS + "?contratoId=" + contrato)),
				"$.content[*].contratoId")).hasSize(2).containsOnly(contrato.toString());

		// Editar o honorário: não passa do contrato, mas sai dele com contratoId nulo.
		String honorario = HONORARIOS + "/" + campo(primeiro, "$.id");
		assertThat(campo(api.alterar(proprietario, honorario, honorarioJson(cliente, processo, "2000.01", contrato)),
				"$.type")).isEqualTo("/problemas/honorarios-excedem-contrato");
		MvcTestResult semContrato = api.alterar(proprietario, honorario, honorarioJson(cliente, processo, "2000", null));
		assertThat(semContrato).hasStatus(HttpStatus.OK);
		assertThat(campo(semContrato, "$.contratoId")).isEqualTo("null");
		assertThat(corpo(api.auditoria(proprietario, "entidade=HONORARIO&entidadeId=" + campo(primeiro, "$.id"))))
				.contains("contratoId");

		// O contrato com honorários não muda de cliente, não fica abaixo da soma e não sai.
		String uri = CONTRATOS + "/" + contrato;
		assertThat(campo(api.alterar(proprietario, uri, contratoJson(cliente, processo, "999.99")), "$.type"))
				.isEqualTo("/problemas/contrato-abaixo-dos-honorarios");
		assertThat(campo(api.alterar(proprietario, uri, contratoJson(outroCliente, null, "3000")), "$.type"))
				.isEqualTo("/problemas/contrato-com-honorarios");
		assertThat(campo(api.excluir(proprietario, uri), "$.type")).isEqualTo("/problemas/contrato-com-honorarios");
		MvcTestResult alterado = api.alterar(proprietario, uri, contratoJson(cliente, processo, "1000"));
		assertThat(alterado).hasStatus(HttpStatus.OK);
		assertThat(campo(alterado, "$.valorDisponivel")).isEqualTo("0.0");
	}

	// CT177
	@Test
	void encerrarCancelarEReabrirMudamOStatusEOContratoFinalizadoNaoRecebeHonorario() {
		UUID cliente = api.cliente(proprietario);
		UUID processo = api.processoCom(proprietario, cliente);
		UUID contrato = UUID.fromString(campo(
				api.registrarContrato(proprietario, cliente, null, "5000", "2026-01-01", null), "$.id"));
		MvcTestResult ligado = api.registrarHonorarioNoContrato(proprietario, cliente, processo, "1000", contrato);
		String uri = CONTRATOS + "/" + contrato;

		MvcTestResult encerrado = api.acionar(proprietario, uri + "/encerrar");
		assertThat(encerrado).hasStatus(HttpStatus.OK);
		assertThat(campo(encerrado, "$.status")).isEqualTo("ENCERRADO");
		assertThat(api.acionar(proprietario, uri + "/encerrar")).as("sem mudança").hasStatus(HttpStatus.OK);
		assertThat(campo(api.acionar(proprietario, uri + "/cancelar"), "$.type"))
				.isEqualTo("/problemas/transicao-de-status-invalida");
		assertThat(campo(api.alterar(proprietario, uri, contratoJson(cliente, null, "6000")), "$.type"))
				.isEqualTo("/problemas/contrato-nao-editavel");
		assertThat(campo(api.registrarHonorarioNoContrato(proprietario, cliente, processo, "1", contrato), "$.type"))
				.isEqualTo("/problemas/contrato-nao-vinculavel");
		// O honorário que já estava continua no contrato e pode ser editado.
		assertThat(api.alterar(proprietario, HONORARIOS + "/" + campo(ligado, "$.id"),
				honorarioJson(cliente, processo, "1200", contrato))).hasStatus(HttpStatus.OK);

		assertThat(campo(api.acionar(proprietario, uri + "/reabrir"), "$.status")).isEqualTo("VIGENTE");
		assertThat(campo(api.acionar(proprietario, uri + "/cancelar"), "$.status")).isEqualTo("CANCELADO");
		assertThat(JsonPath.<List<String>>read(
				corpo(api.obter(proprietario, CONTRATOS + "?status=CANCELADO,ENCERRADO")), "$.content[*].id"))
				.containsExactly(contrato.toString());

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=CONTRATO&acao=CONTRATO_STATUS_ALTERADO&entidadeId=" + contrato, 3);
		assertThat(registros).hasSize(3);
	}

	// CT178
	@Test
	void contratoVigenteComOFimPassadoEstaVencido() {
		UUID cliente = api.cliente(proprietario);
		String vencido = campo(api.registrarContrato(proprietario, cliente, null, "100", "2025-01-01", "2025-12-31"),
				"$.id");
		String semFim = campo(api.registrarContrato(proprietario, cliente, null, "100", "2025-01-01", null), "$.id");
		String encerrado = campo(api.registrarContrato(proprietario, cliente, null, "100", "2025-01-01",
				"2025-06-30"), "$.id");
		api.acionar(proprietario, CONTRATOS + "/" + encerrado + "/encerrar");

		assertThat(campo(api.obter(proprietario, CONTRATOS + "/" + vencido), "$.vencido")).isEqualTo("true");
		assertThat(campo(api.obter(proprietario, CONTRATOS + "/" + vencido), "$.status")).isEqualTo("VIGENTE");
		assertThat(campo(api.obter(proprietario, CONTRATOS + "/" + encerrado), "$.vencido")).isEqualTo("false");
		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario,
				CONTRATOS + "?clienteId=" + cliente + "&vencido=true")), "$.content[*].id")).containsExactly(vencido);
		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario,
				CONTRATOS + "?clienteId=" + cliente + "&vencido=false")), "$.content[*].id"))
				.containsExactlyInAnyOrder(semFim, encerrado);
	}

	// CT179
	@Test
	void clienteEProcessoComContratoNaoSaemEOContratoSemHonorarioSai() {
		UUID cliente = api.cliente(proprietario);
		UUID processo = api.processoCom(proprietario, cliente);
		String contrato = campo(api.registrarContrato(proprietario, cliente, processo, "100", "2026-01-01", null),
				"$.id");

		assertThat(campo(api.excluir(proprietario, "/api/processos/" + processo), "$.type"))
				.isEqualTo("/problemas/processo-com-contratos");
		assertThat(campo(api.excluir(proprietario, "/api/clientes/" + cliente), "$.type"))
				.isIn("/problemas/cliente-vinculado-a-processo", "/problemas/cliente-com-contratos");

		assertThat(api.excluir(proprietario, CONTRATOS + "/" + contrato)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.obter(proprietario, CONTRATOS + "/" + contrato)).hasStatus(HttpStatus.NOT_FOUND);
		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=CONTRATO&acao=CONTRATO_EXCLUIDO&entidadeId=" + contrato, 1);
		assertThat(registros).hasSize(1);
		assertThat(api.excluir(proprietario, "/api/processos/" + processo)).hasStatus(HttpStatus.NO_CONTENT);

		UUID semProcesso = api.cliente(proprietario);
		api.registrarContrato(proprietario, semProcesso, null, "100", "2026-01-01", null);
		assertThat(campo(api.excluir(proprietario, "/api/clientes/" + semProcesso), "$.type"))
				.isEqualTo("/problemas/cliente-com-contratos");
	}

	private static String contratoJson(UUID cliente, UUID processo, String valor) {
		return """
				{"clienteId": "%s", "processoId": %s, "objeto": "Prestação de serviços", "valor": %s,
				 "inicio": "2026-01-01"}""".formatted(cliente, processo == null ? "null" : "\"" + processo + "\"",
				valor);
	}

	private static String honorarioJson(UUID cliente, UUID processo, String valor, UUID contrato) {
		return """
				{"clienteId": "%s", "processoId": "%s", "tipo": "FIXO", "valor": %s, "descricao": "Honorário",
				 "contratoId": %s}""".formatted(cliente, processo, valor,
				contrato == null ? "null" : "\"" + contrato + "\"");
	}

}
