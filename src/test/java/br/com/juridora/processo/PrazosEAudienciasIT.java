package br.com.juridora.processo;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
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
 * HU27 – prazos e audiências do processo pela API, com PostgreSQL real e a aplicação conectada
 * como {@code app_user} (RLS valendo).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PrazosEAudienciasIT {

	private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	Cadastro escritorio;

	String proprietario;

	UUID processo;

	LocalDate hoje;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		escritorio = api.cadastrarEscritorio();
		proprietario = api.token(escritorio.email());
		processo = api.processo(proprietario);
		hoje = LocalDate.now(FUSO);
	}

	// ------------------------------------------------------------------ prazos

	@Test
	void agendaPrazoComPadroesEDetalha() {
		MvcTestResult criado = api.postar(proprietario, prazos(), """
				{"descricao": "  Contestação  ", "dataInicio": "%s", "dataFim": "%s"}"""
				.formatted(hoje, hoje.plusDays(15)));

		assertThat(criado).hasStatus(HttpStatus.CREATED);
		String id = campo(criado, "$.id");
		assertThat(criado.getResponse().getHeader(HttpHeaders.LOCATION)).endsWith(prazos() + "/" + id);
		assertThat(campo(criado, "$.descricao")).isEqualTo("Contestação");
		assertThat(campo(criado, "$.responsavelId")).isEqualTo(escritorio.usuarioId().toString());
		assertThat(campo(criado, "$.prioridade")).isEqualTo("MEDIA");
		assertThat(campo(criado, "$.status")).isEqualTo("PENDENTE");
		assertThat(JsonPath.<Boolean>read(corpo(criado), "$.vencido")).isFalse();

		MvcTestResult detalhe = api.obter(proprietario, prazos() + "/" + id);
		assertThat(detalhe).hasStatus(HttpStatus.OK);
		assertThat(campo(detalhe, "$.dataFim")).isEqualTo(hoje.plusDays(15).toString());
	}

	@Test
	void listaPorDataFinalComVencidoEFiltroDeStatus() {
		api.prazo(proprietario, processo, hoje.plusDays(10).toString());
		UUID vencido = api.prazo(proprietario, processo, hoje.minusDays(1).toString());
		UUID cumprido = api.prazo(proprietario, processo, hoje.toString());
		assertThat(api.acionar(proprietario, prazos() + "/" + cumprido + "/cumprir")).hasStatus(HttpStatus.OK);

		MvcTestResult todos = api.obter(proprietario, prazos());
		assertThat(JsonPath.<List<String>>read(corpo(todos), "$[*].dataFim")).containsExactly(
				hoje.minusDays(1).toString(), hoje.toString(), hoje.plusDays(10).toString());
		assertThat(JsonPath.<List<Boolean>>read(corpo(todos), "$[*].vencido")).containsExactly(true, false, false);

		MvcTestResult pendentes = api.obter(proprietario, prazos() + "?status=PENDENTE");
		assertThat(JsonPath.<List<String>>read(corpo(pendentes), "$[*].id")).hasSize(2)
				.contains(vencido.toString());
		MvcTestResult encerrados = api.obter(proprietario, prazos() + "?status=CUMPRIDO&status=CANCELADO");
		assertThat(JsonPath.<List<String>>read(corpo(encerrados), "$[*].id")).containsExactly(cumprido.toString());
	}

	@Test
	void dadosInvalidosDoPrazoRespondem400() {
		assertThat(api.registrarPrazo(proprietario, processo, "   ", hoje.toString()))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, prazos(), "{\"descricao\": \"Sem data\"}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, prazos(), """
				{"descricao": "Invertido", "dataInicio": "%s", "dataFim": "%s"}""".formatted(hoje, hoje.minusDays(1))))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, prazos(), """
				{"descricao": "Prioridade", "dataFim": "%s", "prioridade": "URGENTE"}""".formatted(hoje)))
				.hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void responsavelPrecisaSerUsuarioAtivoDoEscritorio() {
		UUID advogado = api.membro(proprietario, "adv-" + UUID.randomUUID() + "@exemplo.com", "Advogado");
		MvcTestResult delegado = api.postar(proprietario, prazos(), """
				{"descricao": "Recurso", "dataFim": "%s", "responsavelId": "%s"}""".formatted(hoje, advogado));
		assertThat(delegado).hasStatus(HttpStatus.CREATED);
		assertThat(campo(delegado, "$.responsavelId")).isEqualTo(advogado.toString());

		MvcTestResult inexistente = api.postar(proprietario, prazos(), """
				{"descricao": "Recurso", "dataFim": "%s", "responsavelId": "%s"}""".formatted(hoje, UUID.randomUUID()));
		assertThat(inexistente).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(inexistente, "$.type")).isEqualTo("/problemas/responsavel-nao-vinculavel");

		// Desativado: não entra como novo, mas quem já era continua ao editar outros dados.
		api.acionar(proprietario, "/api/usuarios/" + advogado + "/desativar");
		assertThat(api.postar(proprietario, prazos(), """
				{"descricao": "Outro", "dataFim": "%s", "responsavelId": "%s"}""".formatted(hoje, advogado)))
				.hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		MvcTestResult editado = api.alterar(proprietario, prazos() + "/" + campo(delegado, "$.id"), """
				{"descricao": "Recurso de apelação", "dataFim": "%s"}""".formatted(hoje));
		assertThat(editado).hasStatus(HttpStatus.OK);
		assertThat(campo(editado, "$.responsavelId")).isEqualTo(advogado.toString());
	}

	@Test
	void fluxoDeStatusDoPrazo() {
		String prazo = prazos() + "/" + api.prazo(proprietario, processo, hoje.toString());

		assertThat(campo(api.acionar(proprietario, prazo + "/cancelar"), "$.status")).isEqualTo("CANCELADO");
		MvcTestResult invalida = api.acionar(proprietario, prazo + "/cumprir");
		assertThat(invalida).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(invalida, "$.type")).isEqualTo("/problemas/transicao-de-status-invalida");
		MvcTestResult editarEncerrado = api.alterar(proprietario, prazo, """
				{"descricao": "Editado", "dataFim": "%s"}""".formatted(hoje));
		assertThat(editarEncerrado).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(editarEncerrado, "$.type")).isEqualTo("/problemas/prazo-finalizado");

		assertThat(campo(api.acionar(proprietario, prazo + "/reabrir"), "$.status")).isEqualTo("PENDENTE");
		assertThat(campo(api.acionar(proprietario, prazo + "/cumprir"), "$.status")).isEqualTo("CUMPRIDO");
		assertThat(api.excluir(proprietario, prazo)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.obter(proprietario, prazo)).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void processoInativoNaoAgendaNemReabreMasEncerraELista() {
		String pendente = prazos() + "/" + api.prazo(proprietario, processo, hoje.toString());
		String cumprido = prazos() + "/" + api.prazo(proprietario, processo, hoje.toString());
		api.acionar(proprietario, cumprido + "/cumprir");
		String audiencia = audiencias() + "/" + api.audiencia(proprietario, processo, futuro(2));

		api.acionar(proprietario, "/api/processos/" + processo + "/suspender");
		List<MvcTestResult> recusadas = List.of(api.registrarPrazo(proprietario, processo, "Novo", hoje.toString()),
				api.alterar(proprietario, pendente, """
						{"descricao": "Editado", "dataFim": "%s"}""".formatted(hoje)),
				api.acionar(proprietario, cumprido + "/reabrir"),
				api.agendarAudiencia(proprietario, processo, futuro(3)));
		assertThat(recusadas).allSatisfy(resposta -> {
			assertThat(resposta).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
			assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/processo-nao-ativo");
		});
		assertThat(api.acionar(proprietario, pendente + "/cancelar")).hasStatus(HttpStatus.OK);
		assertThat(api.acionar(proprietario, audiencia + "/cancelar")).hasStatus(HttpStatus.OK);
		assertThat(api.excluir(proprietario, cumprido)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario, prazos())), "$[*].id")).hasSize(1);
	}

	// -------------------------------------------------------------- audiências

	@Test
	void agendaRedesignaECancelaAudiencia() {
		MvcTestResult criada = api.postar(proprietario, audiencias(), """
				{"tipo": "INSTRUCAO_E_JULGAMENTO", "dataHora": "%s", "local": " Sala 3 ",
				 "observacoes": "Levar testemunhas"}""".formatted(futuro(5)));

		assertThat(criada).hasStatus(HttpStatus.CREATED);
		String audiencia = audiencias() + "/" + campo(criada, "$.id");
		assertThat(campo(criada, "$.status")).isEqualTo("AGENDADA");
		assertThat(campo(criada, "$.local")).isEqualTo("Sala 3");
		assertThat(campo(criada, "$.responsavelId")).isEqualTo(escritorio.usuarioId().toString());
		assertThat(ZonedDateTime.parse(campo(criada, "$.dataHora")).toInstant())
				.isEqualTo(ZonedDateTime.parse(futuro(5)).toInstant());

		MvcTestResult redesignada = api.alterar(proprietario, audiencia, """
				{"tipo": "INSTRUCAO_E_JULGAMENTO", "dataHora": "%s", "local": "Sala 5"}""".formatted(futuro(9)));
		assertThat(redesignada).hasStatus(HttpStatus.OK);
		assertThat(campo(redesignada, "$.local")).isEqualTo("Sala 5");
		assertThat(JsonPath.<Object>read(corpo(redesignada), "$.observacoes")).isNull();

		MvcTestResult realizarFutura = api.acionar(proprietario, audiencia + "/realizar");
		assertThat(realizarFutura).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(realizarFutura, "$.type")).isEqualTo("/problemas/transicao-de-status-invalida");
		assertThat(campo(api.acionar(proprietario, audiencia + "/cancelar"), "$.status")).isEqualTo("CANCELADA");
		MvcTestResult editarCancelada = api.alterar(proprietario, audiencia, """
				{"tipo": "UNA", "dataHora": "%s"}""".formatted(futuro(9)));
		assertThat(campo(editarCancelada, "$.type")).isEqualTo("/problemas/audiencia-finalizada");
	}

	@Test
	void realizaAudienciaPassadaEListaEmOrdem() {
		String passada = audiencias() + "/" + api.audiencia(proprietario, processo, passado(1));
		api.audiencia(proprietario, processo, futuro(1));

		assertThat(campo(api.acionar(proprietario, passada + "/realizar"), "$.status")).isEqualTo("REALIZADA");
		MvcTestResult lista = api.obter(proprietario, audiencias());
		assertThat(JsonPath.<List<String>>read(corpo(lista), "$[*].status")).containsExactly("REALIZADA", "AGENDADA");
		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario, audiencias() + "?status=AGENDADA")),
				"$[*].status")).containsExactly("AGENDADA");
	}

	@Test
	void dadosInvalidosDaAudienciaRespondem400() {
		assertThat(api.postar(proprietario, audiencias(), "{\"dataHora\": \"%s\"}".formatted(futuro(1))))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, audiencias(), "{\"tipo\": \"UNA\"}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.postar(proprietario, audiencias(), "{\"tipo\": \"PALESTRA\", \"dataHora\": \"%s\"}"
				.formatted(futuro(1)))).hasStatus(HttpStatus.BAD_REQUEST);
	}

	// ------------------------------------------------------- isolamento e auditoria

	@Test
	void itemDeOutroProcessoOuEscritorioResponde404() {
		UUID outroProcesso = api.processo(proprietario);
		UUID prazoDoOutro = api.prazo(proprietario, outroProcesso, hoje.toString());
		UUID audienciaDoOutro = api.audiencia(proprietario, outroProcesso, futuro(1));

		MvcTestResult prazo = api.obter(proprietario, prazos() + "/" + prazoDoOutro);
		assertThat(prazo).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(prazo, "$.type")).isEqualTo("/problemas/prazo-nao-encontrado");
		MvcTestResult audiencia = api.acionar(proprietario, audiencias() + "/" + audienciaDoOutro + "/cancelar");
		assertThat(audiencia).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(audiencia, "$.type")).isEqualTo("/problemas/audiencia-nao-encontrada");

		Cadastro outro = api.cadastrarEscritorio();
		String intruso = api.token(outro.email());
		assertThat(api.obter(intruso, prazos())).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.registrarPrazo(intruso, processo, "Invasão", hoje.toString()))
				.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.excluir(intruso, "/api/processos/" + outroProcesso + "/audiencias/" + audienciaDoOutro))
				.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.obter(proprietario, "/api/processos/" + outroProcesso + "/audiencias/" + audienciaDoOutro))
				.hasStatus(HttpStatus.OK);
	}

	@Test
	void excluirOProcessoLevaPrazosEAudiencias() {
		api.prazo(proprietario, processo, hoje.toString());
		api.audiencia(proprietario, processo, futuro(1));

		assertThat(api.excluir(proprietario, "/api/processos/" + processo)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.obter(proprietario, prazos())).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void cadaMudancaFicaNaAuditoriaDoProcesso() {
		String id = api.prazo(proprietario, processo, hoje.toString()).toString();
		String prazo = prazos() + "/" + id;
		api.alterar(proprietario, prazo, """
				{"descricao": "Contestação", "dataFim": "%s"}""".formatted(hoje));
		// Sem mudança: não gera registro.
		api.alterar(proprietario, prazo, """
				{"descricao": "Contestação", "dataFim": "%s"}""".formatted(hoje));
		api.acionar(proprietario, prazo + "/cumprir");
		api.acionar(proprietario, prazo + "/cumprir");
		String audiencia = api.audiencia(proprietario, processo, futuro(1)).toString();
		api.excluir(proprietario, audiencias() + "/" + audiencia);

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=PROCESSO&entidadeId=" + processo, 6);

		assertThat(registros).extracting(registro -> registro.get("acao")).containsExactly("AUDIENCIA_REMOVIDA",
				"AUDIENCIA_AGENDADA", "PRAZO_STATUS_ALTERADO", "PRAZO_ALTERADO", "PRAZO_REGISTRADO",
				"PROCESSO_CADASTRADO");
		assertThat(registros.get(2).get("antes")).isEqualTo(Map.of("prazoId", id, "status", "PENDENTE"));
		assertThat(registros.get(2).get("depois")).isEqualTo(Map.of("prazoId", id, "status", "CUMPRIDO"));
		assertThat(registros.get(3).get("antes")).isEqualTo(Map.of("prazoId", id, "descricao", "Prazo"));
		assertThat(registros.get(3).get("depois")).isEqualTo(Map.of("prazoId", id, "descricao", "Contestação"));
		assertThat(registros.get(4).get("depois")).isEqualTo(Map.of("prazoId", id, "descricao", "Prazo",
				"responsavelId", escritorio.usuarioId().toString(), "dataFim", hoje.toString(), "prioridade", "MEDIA",
				"status", "PENDENTE"));
		assertThat(registros.get(0).get("antes")).isInstanceOf(Map.class);
		assertThat(((Map<?, ?>) registros.get(0).get("antes")).get("tipo")).isEqualTo("CONCILIACAO");
	}

	// ---------------------------------------------------------------------- apoio

	private String prazos() {
		return "/api/processos/" + processo + "/prazos";
	}

	private String audiencias() {
		return "/api/processos/" + processo + "/audiencias";
	}

	/** Daqui a tantos dias, às 14h no fuso dos escritórios, em ISO com fuso. */
	private String futuro(int dias) {
		return hoje.plusDays(dias).atTime(14, 0).atZone(FUSO).toOffsetDateTime().toString();
	}

	private String passado(int dias) {
		return hoje.minusDays(dias).atTime(14, 0).atZone(FUSO).toOffsetDateTime().toString();
	}

}
