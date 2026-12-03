package br.com.juridora.portabilidade;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static br.com.juridora.ApoioApi.cpf;
import static br.com.juridora.ApoioApi.emailUnico;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import br.com.juridora.ApoioApi;
import br.com.juridora.ApoioApi.Cadastro;
import br.com.juridora.TestcontainersConfiguration;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.portabilidade.aplicacao.PortabilidadeServico;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * HU35 – backup e exportação dos dados do escritório, com PostgreSQL real e RLS valendo. O pacote
 * é gerado depois do commit, em outra thread: os testes esperam a solicitação concluir
 * ({@link ApoioApi#solicitacaoConcluida}) e abrem o ZIP baixado.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PortabilidadeIT {

	private static final String SOLICITACOES = "/api/portabilidade/solicitacoes/";

	@Autowired
	MockMvcTester mvc;

	@Autowired
	TenantContext tenantContext;

	@Autowired
	TransactionTemplate transacao;

	@Autowired
	JdbcClient jdbc;

	@Autowired
	PortabilidadeServico portabilidade;

	ApoioApi api;

	Cadastro escritorio;

	String proprietario;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		escritorio = api.cadastrarEscritorio();
		proprietario = api.token(escritorio.email());
	}

	// CT200
	@Test
	void backupTrazTodosOsDadosDoEscritorioOsArquivosEOManifesto() {
		assertThat(api.cadastrarCliente(proprietario, "Maria do Backup", cpf())).hasStatus(HttpStatus.CREATED);
		UUID cliente = api.cliente(proprietario);
		UUID documento = api.documento(proprietario, "/api/clientes/" + cliente);
		api.processo(proprietario);
		api.atividade(proprietario);
		api.contaPagar(proprietario);

		MvcTestResult pedido = api.solicitarBackup(proprietario);
		assertThat(pedido).hasStatus(HttpStatus.ACCEPTED);
		UUID id = UUID.fromString(campo(pedido, "$.id"));
		assertThat(pedido.getResponse().getHeader(HttpHeaders.LOCATION)).isEqualTo(SOLICITACOES + id);
		assertThat(campo(pedido, "$.tipo")).isEqualTo("BACKUP");
		assertThat(campo(pedido, "$.formato")).isEqualTo("JSON");
		assertThat(campo(pedido, "$.status")).isIn("PENDENTE", "EM_ANDAMENTO", "CONCLUIDA");
		assertThat(campo(pedido, "$.solicitadaPor")).isEqualTo(escritorio.usuarioId().toString());

		Map<String, Object> concluida = api.solicitacaoConcluida(proprietario, id);
		assertThat(concluida.get("expiraEm")).isNotNull();
		assertThat(concluida.get("erro")).isNull();

		MvcTestResult baixado = api.obter(proprietario, SOLICITACOES + id + "/arquivo");
		assertThat(baixado).hasStatus(HttpStatus.OK);
		byte[] zip = baixado.getResponse().getContentAsByteArray();
		assertThat(baixado.getResponse().getContentType()).isEqualTo("application/zip");
		assertThat(baixado.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION)).startsWith("attachment")
				.contains("juridora-backup-" + LocalDate.now(ZoneId.of("America/Sao_Paulo")) + ".zip");
		assertThat(baixado.getResponse().getHeader(HttpHeaders.ETAG)).isEqualTo("\"" + sha256(zip) + "\"");
		assertThat(baixado.getResponse().getHeader(HttpHeaders.CACHE_CONTROL)).contains("no-store");
		assertThat(sha256(zip)).isEqualTo(concluida.get("sha256"));
		assertThat(((Number) concluida.get("tamanho")).longValue()).isEqualTo(zip.length);

		Map<String, byte[]> arquivos = descompactar(zip);
		assertThat(arquivos).containsKeys("manifesto.json", "escritorio/escritorio.json", "usuarios/usuario.json",
				"usuarios/grupo.json", "usuarios/grupo_permissao.json", "clientes/cliente.json",
				"processos/processo.json", "atividades/atividade.json", "financeiro/conta_pagar.json",
				"documentos/documento.json", "documentos/arquivos/" + documento + "-peticao.pdf",
				"auditoria/registro_auditoria.json");
		assertThat(arquivos.keySet()).noneMatch(caminho -> caminho.startsWith("notificacoes"));
		assertThat(arquivos.get("documentos/arquivos/" + documento + "-peticao.pdf")).isEqualTo(ApoioApi.PDF);

		String clientes = texto(arquivos, "clientes/cliente.json");
		assertThat(clientes).contains("Maria do Backup").doesNotContain("tenant_id");
		assertThat(JsonPath.<List<Object>>read(clientes, "$")).hasSize(2);
		assertThat(JsonPath.<List<String>>read(clientes, "$[*].telefones")).isNotNull();
		String escritorioJson = texto(arquivos, "escritorio/escritorio.json");
		assertThat(JsonPath.<String>read(escritorioJson, "$[0].id")).isEqualTo(escritorio.escritorioId().toString());
		// Sem o hash da senha nem a chave interna do armazenamento.
		String usuarios = texto(arquivos, "usuarios/usuario.json");
		assertThat(usuarios).contains(escritorio.email()).doesNotContain("senha_hash").doesNotContain("$2a$")
				.doesNotContain("$2b$");
		assertThat(texto(arquivos, "documentos/documento.json")).contains("peticao.pdf")
				.doesNotContain("chave_armazenamento");

		String manifesto = texto(arquivos, "manifesto.json");
		assertThat(JsonPath.<String>read(manifesto, "$.formato")).isEqualTo("juridora-portabilidade");
		assertThat(JsonPath.<Integer>read(manifesto, "$.versao")).isEqualTo(1);
		assertThat(JsonPath.<String>read(manifesto, "$.tipo")).isEqualTo("BACKUP");
		assertThat(JsonPath.<String>read(manifesto, "$.escritorioId")).isEqualTo(escritorio.escritorioId().toString());
		List<Map<String, Object>> conferidos = JsonPath.read(manifesto, "$.arquivos");
		assertThat(conferidos).hasSize(arquivos.size() - 1).allSatisfy(arquivo -> {
			byte[] conteudo = arquivos.get((String) arquivo.get("caminho"));
			assertThat(conteudo).as((String) arquivo.get("caminho")).isNotNull();
			assertThat(arquivo).containsEntry("sha256", sha256(conteudo));
			assertThat(((Number) arquivo.get("tamanho")).longValue()).isEqualTo(conteudo.length);
		});
		assertThat(conferidos).filteredOn(arquivo -> "clientes/cliente.json".equals(arquivo.get("caminho")))
				.singleElement().satisfies(arquivo -> assertThat(arquivo).containsEntry("linhas", 2));

		List<Map<String, Object>> auditoria = api.registrosDeAuditoria(proprietario, "entidade=PORTABILIDADE", 2);
		assertThat(auditoria).extracting(registro -> registro.get("acao"))
				.containsExactlyInAnyOrder("PORTABILIDADE_SOLICITADA", "PORTABILIDADE_BAIXADA");
	}

	// CT201
	@Test
	void exportacaoTrazSoOsConjuntosEscolhidosEmCsvParaPlanilha() {
		assertThat(api.cadastrarCliente(proprietario, "Silva; José", cpf())).hasStatus(HttpStatus.CREATED);
		api.processo(proprietario);
		api.atividade(proprietario);

		MvcTestResult pedido = api.solicitarExportacao(proprietario, "[\"PROCESSOS\", \"CLIENTES\"]", "CSV");
		assertThat(pedido).hasStatus(HttpStatus.ACCEPTED);
		assertThat(campo(pedido, "$.tipo")).isEqualTo("EXPORTACAO");
		assertThat(JsonPath.<List<String>>read(corpo(pedido), "$.conjuntos")).containsExactly("CLIENTES", "PROCESSOS");
		UUID id = UUID.fromString(campo(pedido, "$.id"));
		api.solicitacaoConcluida(proprietario, id);

		MvcTestResult baixado = api.obter(proprietario, SOLICITACOES + id + "/arquivo");
		assertThat(baixado).hasStatus(HttpStatus.OK);
		assertThat(baixado.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION))
				.contains("juridora-exportacao-");
		Map<String, byte[]> arquivos = descompactar(baixado.getResponse().getContentAsByteArray());
		assertThat(arquivos.keySet()).allMatch(caminho -> caminho.equals("manifesto.json")
				|| caminho.startsWith("clientes/") || caminho.startsWith("processos/"));
		assertThat(arquivos).containsKeys("clientes/cliente.csv", "processos/processo.csv", "processos/parte.csv");

		String clientes = texto(arquivos, "clientes/cliente.csv");
		assertThat(clientes).startsWith("﻿id;").contains(";nome;").contains("\r\n")
				.contains(";\"Silva; José\";");
	}

	// CT202
	@Test
	void outroEscritorioNaoApareceNoPacoteNemVeASolicitacao() {
		Cadastro outro = api.cadastrarEscritorio();
		String tokenOutro = api.token(outro.email());
		assertThat(api.cadastrarCliente(tokenOutro, "Cliente do Vizinho", cpf())).hasStatus(HttpStatus.CREATED);

		UUID id = api.backupConcluido(proprietario);
		Map<String, byte[]> arquivos = descompactar(
				api.obter(proprietario, SOLICITACOES + id + "/arquivo").getResponse().getContentAsByteArray());
		assertThat(arquivos.values()).noneSatisfy(conteudo -> assertThat(new String(conteudo, StandardCharsets.UTF_8))
				.contains("Cliente do Vizinho"));
		assertThat(texto(arquivos, "usuarios/usuario.json")).doesNotContain(outro.email());

		for (String caminho : List.of(SOLICITACOES + id, SOLICITACOES + id + "/arquivo")) {
			MvcTestResult resposta = api.obter(tokenOutro, caminho);
			assertThat(resposta).hasStatus(HttpStatus.NOT_FOUND);
			assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/solicitacao-nao-encontrada");
		}
		assertThat(JsonPath.<List<Object>>read(corpo(api.obter(tokenOutro, "/api/portabilidade/solicitacoes")),
				"$.content")).isEmpty();
	}

	// CT203
	@Test
	void umaPorVezNaoBaixaAntesDeProntoEExpiraDepoisDoPrazo() {
		UUID parada = inserir("EM_ANDAMENTO", false);

		MvcTestResult outra = api.solicitarBackup(proprietario);
		assertThat(outra).hasStatus(HttpStatus.CONFLICT);
		assertThat(campo(outra, "$.type")).isEqualTo("/problemas/portabilidade-em-andamento");
		MvcTestResult cedo = api.obter(proprietario, SOLICITACOES + parada + "/arquivo");
		assertThat(cedo).hasStatus(HttpStatus.CONFLICT);
		assertThat(campo(cedo, "$.type")).isEqualTo("/problemas/arquivo-indisponivel");

		UUID vencida = inserir("CONCLUIDA", true);
		MvcTestResult tarde = api.obter(proprietario, SOLICITACOES + vencida + "/arquivo");
		assertThat(tarde).hasStatus(HttpStatus.GONE);
		assertThat(campo(tarde, "$.type")).isEqualTo("/problemas/arquivo-expirado");

		// A manutenção expira a vencida e dá como falha a parada há mais de 2 horas.
		portabilidade.encerrarVencidasEParadas();
		MvcTestResult expirada = api.obter(proprietario, SOLICITACOES + vencida);
		assertThat(campo(expirada, "$.status")).isEqualTo("EXPIRADA");
		assertThat(JsonPath.<Object>read(corpo(expirada), "$.sha256")).isNull();
		assertThat(api.obter(proprietario, SOLICITACOES + vencida + "/arquivo")).hasStatus(HttpStatus.GONE);
		MvcTestResult falhou = api.obter(proprietario, SOLICITACOES + parada);
		assertThat(campo(falhou, "$.status")).isEqualTo("FALHOU");
		assertThat(campo(falhou, "$.erro")).isNotBlank();

		// Livre de novo: o pedido seguinte é aceito, e a lista vem da mais recente.
		UUID nova = api.backupConcluido(proprietario);
		MvcTestResult lista = api.obter(proprietario, "/api/portabilidade/solicitacoes");
		assertThat(JsonPath.<List<String>>read(corpo(lista), "$.content[*].id")).first().isEqualTo(nova.toString());
		assertThat(JsonPath.<Integer>read(corpo(lista), "$.page.totalElements")).isEqualTo(3);
	}

	// CT204
	@Test
	void soOProprietarioPedeEPedidoInvalidoResponde400() {
		String email = emailUnico();
		api.membro(proprietario, email, "Gerente");
		String gerente = api.token(email);
		UUID id = api.backupConcluido(proprietario);

		for (MvcTestResult resposta : List.of(api.solicitarBackup(gerente),
				api.solicitarExportacao(gerente, "[\"CLIENTES\"]", "CSV"),
				api.obter(gerente, "/api/portabilidade/solicitacoes"), api.obter(gerente, SOLICITACOES + id),
				api.obter(gerente, SOLICITACOES + id + "/arquivo"))) {
			assertThat(resposta).hasStatus(HttpStatus.FORBIDDEN);
		}

		assertThat(api.solicitarExportacao(proprietario, "[]", "CSV")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.solicitarExportacao(proprietario, "[\"CLIENTES\"]", "XML")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.solicitarExportacao(proprietario, "[\"SENHAS\"]", "JSON")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.obter(proprietario, SOLICITACOES + UUID.randomUUID())).hasStatus(HttpStatus.NOT_FOUND);
	}

	/** Uma solicitação gravada direto no banco: parada há 3 horas ou concluída e vencida ontem. */
	private UUID inserir(String status, boolean concluida) {
		UUID id = UUID.randomUUID();
		tenantContext.executarComo(escritorio.escritorioId(), escritorio.usuarioId(),
				() -> transacao.executeWithoutResult(estado -> jdbc.sql("""
						insert into solicitacao_portabilidade (id, tenant_id, tipo, formato, conjuntos, status,
						       chave_armazenamento, tamanho, sha256, iniciada_em, concluida_em, expira_em,
						       created_at, updated_at, created_by)
						values (:id, :tenant, 'BACKUP', 'JSON', array['CLIENTES'], :status,
						        :chave, :tamanho, :sha256, now() - interval '9 days',
						        :concluida, :expira, now() - interval '9 days', now() - interval '3 hours', :usuario)""")
						.param("id", id)
						.param("tenant", escritorio.escritorioId())
						.param("status", status)
						.param("chave", concluida ? escritorio.escritorioId() + "/" + UUID.randomUUID() : null)
						.param("tamanho", concluida ? 10L : null)
						.param("sha256", concluida ? "0".repeat(64) : null)
						.param("concluida", concluida ? Timestamp.from(Instant.now().minusSeconds(8 * 86400)) : null)
						.param("expira", concluida ? Timestamp.from(Instant.now().minusSeconds(86400)) : null)
						.param("usuario", escritorio.usuarioId())
						.update()));
		return id;
	}

	private static Map<String, byte[]> descompactar(byte[] zip) {
		Map<String, byte[]> arquivos = new LinkedHashMap<>();
		try (ZipInputStream entrada = new ZipInputStream(new ByteArrayInputStream(zip))) {
			for (ZipEntry item = entrada.getNextEntry(); item != null; item = entrada.getNextEntry()) {
				arquivos.put(item.getName(), entrada.readAllBytes());
			}
		}
		catch (IOException excecao) {
			throw new UncheckedIOException(excecao);
		}
		return arquivos;
	}

	private static String texto(Map<String, byte[]> arquivos, String caminho) {
		assertThat(arquivos).containsKey(caminho);
		return new String(arquivos.get(caminho), StandardCharsets.UTF_8);
	}

	private static String sha256(byte[] conteudo) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(conteudo));
		}
		catch (NoSuchAlgorithmException excecao) {
			throw new IllegalStateException(excecao);
		}
	}

}
