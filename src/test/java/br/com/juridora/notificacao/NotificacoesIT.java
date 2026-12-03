package br.com.juridora.notificacao;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.emailUnico;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.juridora.ApoioApi;
import br.com.juridora.ApoioApi.Cadastro;
import br.com.juridora.TestcontainersConfiguration;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.notificacao.aplicacao.CentralDeNotificacoesServico;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * HU34 – central de notificações, com PostgreSQL real e RLS valendo. As notificações são geradas
 * depois do commit, em outra thread: os testes esperam por elas ({@link ApoioApi#notificacoes}) e,
 * para conferir que nada mais chegou, esperam um pouco com a contagem parada ({@link #semMais}).
 */
@SpringBootTest(properties = "juridora.planos.free.usuarios-ativos=10")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class NotificacoesIT {

	private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

	@Autowired
	MockMvcTester mvc;

	@Autowired
	TenantContext tenantContext;

	@Autowired
	TransactionTemplate transacao;

	@Autowired
	JdbcClient jdbc;

	@Autowired
	CentralDeNotificacoesServico central;

	ApoioApi api;

	Cadastro escritorio;

	String proprietario;

	UUID advogado;

	String tokenAdvogado;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		escritorio = api.cadastrarEscritorio();
		proprietario = api.token(escritorio.email());
		String email = emailUnico();
		advogado = api.membro(proprietario, email, "Advogado");
		tokenAdvogado = api.token(email);
	}

	// CT192
	@Test
	void atividadeDelegadaNotificaONovoResponsavelENaoQuemDelegou() {
		MvcTestResult criada = api.criarAtividade(proprietario, "Protocolar recurso", null, null);
		assertThat(criada).hasStatus(HttpStatus.CREATED);
		UUID atividade = UUID.fromString(campo(criada, "$.id"));

		assertThat(api.delegar(proprietario, atividade, advogado)).hasStatus(HttpStatus.OK);

		Map<String, Object> notificacao = api.notificacoes(tokenAdvogado, 1).getFirst();
		assertThat(notificacao).containsEntry("tipo", "ATIVIDADE_DELEGADA")
				.containsEntry("mensagem", "Atividade delegada a você: “Protocolar recurso”.")
				.containsEntry("entidade", "ATIVIDADE")
				.containsEntry("entidadeId", atividade.toString())
				.containsEntry("autorId", escritorio.usuarioId().toString())
				.containsEntry("lida", false)
				.containsEntry("itemId", null)
				.containsEntry("lidaEm", null);
		assertThat(notificacao.get("ocorridaEm")).isNotNull();

		// Devolver a quem delegou: o advogado não se notifica, e o proprietário recebe.
		assertThat(api.delegar(tokenAdvogado, atividade, escritorio.usuarioId()))
				.hasStatus(HttpStatus.OK);
		assertThat(api.notificacoes(proprietario, 1)).singleElement()
				.satisfies(n -> assertThat(n).containsEntry("autorId", advogado.toString()));
		semMais(tokenAdvogado, 1);
	}

	// CT193
	@Test
	void filaDaEquipeNotificaOsMembrosAtivosMenosQuemDelegou() {
		UUID inativo = api.membro(proprietario, emailUnico(), "Advogado");
		UUID equipe = api.equipe(proprietario, escritorio.usuarioId(), advogado, inativo);
		assertThat(api.acionar(proprietario, "/api/usuarios/" + inativo + "/desativar")).hasStatus(HttpStatus.NO_CONTENT);
		UUID atividade = api.atividade(proprietario);

		assertThat(api.delegar(proprietario, atividade, null, equipe)).hasStatus(HttpStatus.OK);

		Map<String, Object> notificacao = api.notificacoes(tokenAdvogado, 1).getFirst();
		assertThat(notificacao).containsEntry("tipo", "ATIVIDADE_NA_FILA_DA_EQUIPE")
				.containsEntry("entidadeId", atividade.toString());
		assertThat((String) notificacao.get("mensagem")).startsWith("Nova atividade na fila da equipe Equipe ");
		semMais(proprietario, 0);
		// Assumir não notifica ninguém.
		assertThat(api.assumir(tokenAdvogado, atividade)).hasStatus(HttpStatus.OK);
		semMais(proprietario, 0);
	}

	// CT194
	@Test
	void comentarioNotificaOResponsavelQuandoOutraPessoaComenta() {
		UUID atividade = api.atividade(proprietario);
		assertThat(api.delegar(proprietario, atividade, advogado)).hasStatus(HttpStatus.OK);
		api.notificacoes(tokenAdvogado, 1);

		assertThat(api.comentar(tokenAdvogado, atividade, "Vou protocolar hoje")).hasStatus(HttpStatus.CREATED);
		MvcTestResult comentario = api.comentar(proprietario, atividade, "Cliente ligou cobrando");
		assertThat(comentario).hasStatus(HttpStatus.CREATED);

		Map<String, Object> notificacao = api.notificacoes(tokenAdvogado, 2).getFirst();
		assertThat(notificacao).containsEntry("tipo", "ATIVIDADE_COMENTADA")
				.containsEntry("mensagem", "Novo comentário em “Atividade”: Cliente ligou cobrando")
				.containsEntry("entidadeId", atividade.toString())
				.containsEntry("itemId", campo(comentario, "$.id"));
		semMais(tokenAdvogado, 2);
		semMais(proprietario, 0);
	}

	// CT195
	@Test
	void prazoEAudienciaNotificamOResponsavelEARedesignacao() {
		UUID processo = api.processo(proprietario);
		String numero = campo(api.obter(proprietario, "/api/processos/" + processo), "$.numeroCnj");
		LocalDate fim = LocalDate.now(FUSO).plusDays(10);
		LocalDate dia = LocalDate.now(FUSO).plusDays(5);

		MvcTestResult prazo = api.postar(proprietario, "/api/processos/" + processo + "/prazos", """
				{"descricao": "Contestação", "dataFim": "%s", "responsavelId": "%s"}""".formatted(fim, advogado));
		assertThat(prazo).hasStatus(HttpStatus.CREATED);
		// Agendado para si mesmo: nada.
		api.prazo(proprietario, processo, fim.toString());
		MvcTestResult audiencia = api.postar(proprietario, "/api/processos/" + processo + "/audiencias", """
				{"tipo": "INSTRUCAO", "dataHora": "%sT10:00:00-03:00", "responsavelId": "%s"}"""
				.formatted(dia, advogado));
		assertThat(audiencia).hasStatus(HttpStatus.CREATED);
		String rotaDaAudiencia = "/api/processos/" + processo + "/audiencias/" + campo(audiencia, "$.id");
		api.notificacoes(tokenAdvogado, 2);

		assertThat(api.alterar(proprietario, rotaDaAudiencia, """
				{"tipo": "INSTRUCAO", "dataHora": "%sT14:30:00-03:00"}""".formatted(dia.plusDays(1))))
				.hasStatus(HttpStatus.OK);

		List<Map<String, Object>> notificacoes = api.notificacoes(tokenAdvogado, 3);
		String data = "%02d/%02d/%d".formatted(dia.getDayOfMonth(), dia.getMonthValue(), dia.getYear());
		LocalDate novoDia = dia.plusDays(1);
		String novaData = "%02d/%02d/%d".formatted(novoDia.getDayOfMonth(), novoDia.getMonthValue(), novoDia.getYear());
		String dataFim = "%02d/%02d/%d".formatted(fim.getDayOfMonth(), fim.getMonthValue(), fim.getYear());
		assertThat(notificacoes).extracting(n -> n.get("mensagem")).containsExactly(
				"Audiência de instrução redesignada no processo " + numero + ": " + novaData + " às 14:30.",
				"Audiência de instrução atribuída a você no processo " + numero + ": " + data + " às 10:00.",
				"Prazo atribuído a você no processo " + numero + ": “Contestação”, até " + dataFim + ".");
		assertThat(notificacoes).allSatisfy(n -> assertThat(n).containsEntry("entidade", "PROCESSO")
				.containsEntry("entidadeId", processo.toString()));
		assertThat(notificacoes.getLast()).containsEntry("itemId", campo(prazo, "$.id"));
		semMais(proprietario, 0);
	}

	// CT196
	@Test
	void usuarioLeMarcaEExcluiAsProprias() {
		UUID primeira = notificarAdvogado();
		UUID segunda = notificarAdvogado();
		UUID terceira = notificarAdvogado();
		assertThat(campo(api.obter(tokenAdvogado, "/api/notificacoes/contagem"), "$.naoLidas")).isEqualTo("3");
		assertThat(idsDe(api.obter(tokenAdvogado, "/api/notificacoes"))).containsExactly(terceira, segunda, primeira);

		MvcTestResult lida = api.acionar(tokenAdvogado, "/api/notificacoes/" + primeira + "/marcar-como-lida");
		assertThat(lida).hasStatus(HttpStatus.OK);
		assertThat(campo(lida, "$.lida")).isEqualTo("true");
		String lidaEm = campo(lida, "$.lidaEm");
		// De novo: continua com a data da primeira leitura.
		assertThat(campo(api.acionar(tokenAdvogado, "/api/notificacoes/" + primeira + "/marcar-como-lida"), "$.lidaEm"))
				.isEqualTo(lidaEm);
		assertThat(campo(api.obter(tokenAdvogado, "/api/notificacoes/" + primeira), "$.lidaEm")).isEqualTo(lidaEm);
		assertThat(campo(api.obter(tokenAdvogado, "/api/notificacoes/contagem"), "$.naoLidas")).isEqualTo("2");
		assertThat(idsDe(api.obter(tokenAdvogado, "/api/notificacoes?lida=false"))).containsExactly(terceira, segunda);
		assertThat(idsDe(api.obter(tokenAdvogado, "/api/notificacoes?lida=true"))).containsExactly(primeira);

		MvcTestResult todas = api.acionar(tokenAdvogado, "/api/notificacoes/marcar-todas-como-lidas");
		assertThat(todas).hasStatus(HttpStatus.OK);
		assertThat(campo(todas, "$.marcadas")).isEqualTo("2");
		assertThat(campo(api.obter(tokenAdvogado, "/api/notificacoes/contagem"), "$.naoLidas")).isEqualTo("0");
		assertThat(campo(api.acionar(tokenAdvogado, "/api/notificacoes/marcar-todas-como-lidas"), "$.marcadas"))
				.isEqualTo("0");

		assertThat(api.excluir(tokenAdvogado, "/api/notificacoes/" + segunda)).hasStatus(HttpStatus.NO_CONTENT);
		MvcTestResult excluida = api.obter(tokenAdvogado, "/api/notificacoes/" + segunda);
		assertThat(excluida).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(excluida, "$.type")).isEqualTo("/problemas/notificacao-nao-encontrada");
		assertThat(idsDe(api.obter(tokenAdvogado, "/api/notificacoes"))).containsExactly(terceira, primeira);
	}

	// CT197
	@Test
	void notificacaoDeOutroUsuarioOuEscritorioRespondeNaoEncontrada() {
		UUID notificacao = notificarAdvogado();
		String rota = "/api/notificacoes/" + notificacao;
		String outro = api.token(api.cadastrarEscritorio().email());

		for (String token : List.of(proprietario, outro)) {
			assertThat(api.obter(token, rota)).hasStatus(HttpStatus.NOT_FOUND);
			assertThat(api.acionar(token, rota + "/marcar-como-lida")).hasStatus(HttpStatus.NOT_FOUND);
			assertThat(api.excluir(token, rota)).hasStatus(HttpStatus.NOT_FOUND);
			assertThat(idsDe(api.obter(token, "/api/notificacoes"))).doesNotContain(notificacao);
			assertThat(campo(api.acionar(token, "/api/notificacoes/marcar-todas-como-lidas"), "$.marcadas"))
					.isEqualTo("0");
		}
		assertThat(campo(api.obter(tokenAdvogado, rota), "$.lida")).isEqualTo("false");
	}

	// CT198
	@Test
	void excluirAtividadeProcessoOuAudienciaLevaAsNotificacoes() {
		UUID atividade = api.atividade(proprietario);
		assertThat(api.delegar(proprietario, atividade, advogado)).hasStatus(HttpStatus.OK);
		UUID processo = api.processo(proprietario);
		MvcTestResult audiencia = api.postar(proprietario, "/api/processos/" + processo + "/audiencias", """
				{"tipo": "UNA", "dataHora": "%sT10:00:00-03:00", "responsavelId": "%s"}"""
				.formatted(LocalDate.now(FUSO).plusDays(3), advogado));
		assertThat(audiencia).hasStatus(HttpStatus.CREATED);
		MvcTestResult prazo = api.postar(proprietario, "/api/processos/" + processo + "/prazos", """
				{"descricao": "Réplica", "dataFim": "%s", "responsavelId": "%s"}"""
				.formatted(LocalDate.now(FUSO).plusDays(9), advogado));
		assertThat(prazo).hasStatus(HttpStatus.CREATED);
		api.notificacoes(tokenAdvogado, 3);

		assertThat(api.excluir(proprietario, "/api/processos/" + processo + "/audiencias/" + campo(audiencia, "$.id")))
				.hasStatus(HttpStatus.NO_CONTENT);
		esperarQuantidade(tokenAdvogado, 2);
		assertThat(api.excluir(proprietario, "/api/atividades/" + atividade)).hasStatus(HttpStatus.NO_CONTENT);
		esperarQuantidade(tokenAdvogado, 1);
		assertThat(api.excluir(proprietario, "/api/processos/" + processo)).hasStatus(HttpStatus.NO_CONTENT);
		esperarQuantidade(tokenAdvogado, 0);
	}

	// CT199
	@Test
	void limpezaApagaAsLidasAntigasDeTodosOsEscritorios() {
		UUID antiga = notificarAdvogado();
		UUID media = notificarAdvogado();
		UUID recente = notificarAdvogado();
		UUID naoLida = notificarAdvogado();
		lidaHaDias(antiga, 100);
		lidaHaDias(media, 40);
		lidaHaDias(recente, 1);
		lidaHaDias(naoLida, -1);

		central.removerLidasAntigas(90);
		assertThat(idsDe(api.obter(tokenAdvogado, "/api/notificacoes"))).containsExactly(naoLida, recente, media);

		// Pedir menos de 30 dias vale como 30: a lida ontem fica.
		central.removerLidasAntigas(1);
		assertThat(idsDe(api.obter(tokenAdvogado, "/api/notificacoes"))).containsExactly(naoLida, recente);
	}

	/** Delega uma atividade nova ao advogado e devolve o ID da notificação gerada. */
	private UUID notificarAdvogado() {
		int antes = idsDe(api.obter(tokenAdvogado, "/api/notificacoes?size=100")).size();
		UUID atividade = api.atividade(proprietario);
		assertThat(api.delegar(proprietario, atividade, advogado)).hasStatus(HttpStatus.OK);
		return UUID.fromString((String) api.notificacoes(tokenAdvogado, antes + 1).getFirst().get("id"));
	}

	/** Marca como lida há {@code dias} (negativo: deixa não lida), direto no banco, no escritório. */
	private void lidaHaDias(UUID notificacao, int dias) {
		tenantContext.executarComo(escritorio.escritorioId(), escritorio.usuarioId(), () -> {
			transacao.executeWithoutResult(status -> jdbc.sql("""
					update notificacao set lida_em = case when :dias < 0 then null
					                                      else now() - make_interval(days => :dias) end
					 where id = :id""").param("dias", dias).param("id", notificacao).update());
		});
	}

	/** Espera um pouco e confere que o usuário continua com exatamente {@code quantidade}. */
	private void semMais(String token, int quantidade) {
		await().during(Duration.ofMillis(700)).atMost(Duration.ofSeconds(3))
				.untilAsserted(() -> assertThat(idsDe(api.obter(token, "/api/notificacoes?size=100"))).hasSize(quantidade));
	}

	private void esperarQuantidade(String token, int quantidade) {
		await().atMost(Duration.ofSeconds(10))
				.untilAsserted(() -> assertThat(idsDe(api.obter(token, "/api/notificacoes?size=100"))).hasSize(quantidade));
	}

	private static List<UUID> idsDe(MvcTestResult resposta) {
		assertThat(resposta).hasStatus(HttpStatus.OK);
		List<String> ids = JsonPath.read(ApoioApi.corpo(resposta), "$.content[*].id");
		return ids.stream().map(UUID::fromString).toList();
	}

}
