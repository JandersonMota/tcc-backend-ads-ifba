package br.com.juridora.documento;

import static br.com.juridora.ApoioApi.PDF;
import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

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
 * HU33 – documentos anexados a cliente, processo, atividade e contrato, com PostgreSQL real, RLS
 * valendo e o conteúdo no armazenamento em disco ({@code target/documentos-teste}). O espaço do
 * plano é reduzido só aqui, para testar a cota (RN09) com arquivos pequenos.
 */
@SpringBootTest(properties = "juridora.planos.free.armazenamento=8KB")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DocumentosIT {

	private static final Path ARMAZENAMENTO = Path.of("target/documentos-teste");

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

	// CT185
	@Test
	void anexaEBaixaDocumentoDoProcessoEAudita() {
		String processo = "/api/processos/" + api.processo(proprietario);

		MvcTestResult resposta = api.anexar(proprietario, processo, "C:\\fakepath\\Petição inicial.PDF", PDF,
				" Protocolada em 02/12 ");

		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		String id = campo(resposta, "$.id");
		assertThat(resposta.getResponse().getHeader(HttpHeaders.LOCATION)).endsWith(processo + "/documentos/" + id);
		assertThat(campo(resposta, "$.vinculo")).isEqualTo("PROCESSO");
		assertThat(campo(resposta, "$.nomeArquivo")).isEqualTo("Petição inicial.PDF");
		assertThat(campo(resposta, "$.tipoConteudo")).isEqualTo("application/pdf");
		assertThat(campo(resposta, "$.tamanho")).isEqualTo(String.valueOf(PDF.length));
		assertThat(campo(resposta, "$.sha256")).isEqualTo(sha256(PDF));
		assertThat(campo(resposta, "$.descricao")).isEqualTo("Protocolada em 02/12");
		assertThat(campo(resposta, "$.anexadoPor")).isEqualTo(escritorio.usuarioId().toString());
		assertThat(campo(api.obter(proprietario, processo + "/documentos/" + id), "$.nomeArquivo"))
				.isEqualTo("Petição inicial.PDF");

		MvcTestResult download = api.obter(proprietario, processo + "/documentos/" + id + "/conteudo");

		assertThat(download).hasStatus(HttpStatus.OK);
		assertThat(download.getResponse().getContentAsByteArray()).isEqualTo(PDF);
		assertThat(download.getResponse().getContentType()).isEqualTo("application/pdf");
		assertThat(download.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION))
				.startsWith("attachment;").contains("filename*=UTF-8''Peti%C3%A7%C3%A3o%20inicial.PDF");
		assertThat(download.getResponse().getHeader(HttpHeaders.ETAG)).isEqualTo("\"" + sha256(PDF) + "\"");
		assertThat(download.getResponse().getHeader("X-Content-Type-Options")).isEqualTo("nosniff");

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=DOCUMENTO&entidadeId=" + id, 1);
		assertThat(registros.getFirst()).containsEntry("acao", "DOCUMENTO_ANEXADO");
		assertThat(JsonPath.<String>read(registros.getFirst(), "$.depois.nomeArquivo"))
				.isEqualTo("Petição inicial.PDF");
	}

	// CT186
	@Test
	void listaOsDocumentosDeCadaDonoDoMaisRecente() {
		String cliente = "/api/clientes/" + api.cliente(proprietario);
		String atividade = "/api/atividades/" + api.atividade(proprietario);
		String contrato = "/api/financeiro/contratos/" + api.contrato(proprietario);
		UUID primeiro = api.documento(proprietario, cliente);
		UUID segundo = UUID.fromString(campo(api.anexar(proprietario, cliente, "foto.jpg",
				new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2 }, null), "$.id"));
		UUID daAtividade = UUID.fromString(campo(api.anexar(proprietario, atividade, "notas.txt",
				"Ligar para o cliente.".getBytes(StandardCharsets.UTF_8), null), "$.id"));
		UUID doContrato = api.documento(proprietario, contrato);

		MvcTestResult lista = api.obter(proprietario, cliente + "/documentos");

		assertThat(lista).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<String>>read(corpo(lista), "$.content[*].id"))
				.containsExactly(segundo.toString(), primeiro.toString());
		assertThat(JsonPath.<List<String>>read(corpo(lista), "$.content[*].tipoConteudo"))
				.containsExactly("image/jpeg", "application/pdf");
		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario, atividade + "/documentos")),
				"$.content[*].id")).containsExactly(daAtividade.toString());
		assertThat(campo(api.obter(proprietario, contrato + "/documentos/" + doContrato), "$.vinculo"))
				.isEqualTo("CONTRATO");
		// O documento só é encontrado pelo próprio dono.
		MvcTestResult deOutroDono = api.obter(proprietario, atividade + "/documentos/" + primeiro);
		assertThat(deOutroDono).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(deOutroDono, "$.type")).isEqualTo("/problemas/documento-nao-encontrado");
	}

	// CT187
	@Test
	void recusaArquivoForaDoTipoVazioOuGrandeDemais() {
		String cliente = "/api/clientes/" + api.cliente(proprietario);
		byte[] executavel = { 'M', 'Z', (byte) 0x90, 0, 3, 0 };

		assertThat(recusa(api.anexar(proprietario, cliente, "instalador.exe", executavel, null),
				HttpStatus.UNSUPPORTED_MEDIA_TYPE)).isEqualTo("/problemas/tipo-de-arquivo-nao-aceito");
		// A extensão não basta: o começo do arquivo precisa ser do formato.
		assertThat(recusa(api.anexar(proprietario, cliente, "contrato.pdf", executavel, null),
				HttpStatus.UNSUPPORTED_MEDIA_TYPE)).isEqualTo("/problemas/tipo-de-arquivo-nao-aceito");
		assertThat(recusa(api.anexar(proprietario, cliente, "pagina.html",
				"<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8), null),
				HttpStatus.UNSUPPORTED_MEDIA_TYPE)).isEqualTo("/problemas/tipo-de-arquivo-nao-aceito");
		assertThat(recusa(api.anexar(proprietario, cliente, "sem-extensao", PDF, null),
				HttpStatus.UNSUPPORTED_MEDIA_TYPE)).isEqualTo("/problemas/tipo-de-arquivo-nao-aceito");
		assertThat(recusa(api.anexar(proprietario, cliente, "vazio.pdf", new byte[0], null),
				HttpStatus.BAD_REQUEST)).isEqualTo("/problemas/dados-invalidos");

		byte[] grande = new byte[25 * 1024 * 1024 + 1];
		System.arraycopy(PDF, 0, grande, 0, PDF.length);
		assertThat(recusa(api.anexar(proprietario, cliente, "grande.pdf", grande, null),
				HttpStatus.CONTENT_TOO_LARGE)).isEqualTo("/problemas/arquivo-muito-grande");

		assertThat(JsonPath.<Integer>read(corpo(api.obter(proprietario, cliente + "/documentos")),
				"$.page.totalElements")).isZero();
		assertThat(arquivosDoEscritorio()).isEmpty();
	}

	// CT188
	@Test
	void respeitaOEspacoDoPlanoEExcluirLiberaEspaco() {
		String cliente = "/api/clientes/" + api.cliente(proprietario);
		byte[] cincoKb = texto(5 * 1024);
		UUID primeiro = UUID.fromString(campo(api.anexar(proprietario, cliente, "a.txt", cincoKb, null), "$.id"));

		MvcTestResult acima = api.anexar(proprietario, cliente, "b.txt", cincoKb, null);

		assertThat(recusa(acima, HttpStatus.UNPROCESSABLE_CONTENT)).isEqualTo("/problemas/limite-do-plano");
		assertThat(arquivosDoEscritorio()).hasSize(1);
		// Outro escritório tem o próprio espaço.
		String outro = api.token(api.cadastrarEscritorio().email());
		assertThat(api.anexar(outro, "/api/clientes/" + api.cliente(outro), "b.txt", cincoKb, null))
				.hasStatus(HttpStatus.CREATED);

		assertThat(api.excluir(proprietario, cliente + "/documentos/" + primeiro)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.anexar(proprietario, cliente, "b.txt", cincoKb, null)).hasStatus(HttpStatus.CREATED);
	}

	// CT189
	@Test
	void excluiDocumentoApagaOConteudoEAudita() {
		String contrato = "/api/financeiro/contratos/" + api.contrato(proprietario);
		UUID documento = api.documento(proprietario, contrato);
		assertThat(arquivosDoEscritorio()).hasSize(1);

		assertThat(api.excluir(proprietario, contrato + "/documentos/" + documento)).hasStatus(HttpStatus.NO_CONTENT);

		assertThat(api.obter(proprietario, contrato + "/documentos/" + documento)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.obter(proprietario, contrato + "/documentos/" + documento + "/conteudo"))
				.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(api.excluir(proprietario, contrato + "/documentos/" + documento)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(arquivosDoEscritorio()).isEmpty();
		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=DOCUMENTO&entidadeId=" + documento, 2);
		assertThat(registros).extracting(registro -> registro.get("acao"))
				.containsExactly("DOCUMENTO_EXCLUIDO", "DOCUMENTO_ANEXADO");
	}

	// CT190
	@Test
	void documentosSaemJuntoComODonoExcluido() {
		UUID atividade = api.atividade(proprietario);
		UUID cliente = api.cliente(proprietario);
		api.documento(proprietario, "/api/atividades/" + atividade);
		api.documento(proprietario, "/api/atividades/" + atividade);
		api.documento(proprietario, "/api/clientes/" + cliente);

		assertThat(api.excluir(proprietario, "/api/atividades/" + atividade)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.excluir(proprietario, "/api/clientes/" + cliente)).hasStatus(HttpStatus.NO_CONTENT);

		await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(arquivosDoEscritorio()).isEmpty());
		MvcTestResult semDono = api.obter(proprietario, "/api/atividades/" + atividade + "/documentos");
		assertThat(semDono).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(campo(semDono, "$.type")).isEqualTo("/problemas/atividade-nao-encontrada");
		// O espaço volta para o escritório: cabe um arquivo do tamanho da cota.
		assertThat(api.anexar(proprietario, "/api/clientes/" + api.cliente(proprietario), "cota.txt",
				texto(8 * 1024), null)).hasStatus(HttpStatus.CREATED);
	}

	// CT191
	@Test
	void documentoDeOutroEscritorioOuDeDonoInexistenteResponde404() {
		String cliente = "/api/clientes/" + api.cliente(proprietario);
		UUID documento = api.documento(proprietario, cliente);
		String outro = api.token(api.cadastrarEscritorio().email());

		for (MvcTestResult resposta : List.of(api.obter(outro, cliente + "/documentos"),
				api.obter(outro, cliente + "/documentos/" + documento),
				api.obter(outro, cliente + "/documentos/" + documento + "/conteudo"),
				api.anexar(outro, cliente, "intruso.pdf", PDF, null),
				api.excluir(outro, cliente + "/documentos/" + documento))) {
			assertThat(recusa(resposta, HttpStatus.NOT_FOUND)).isEqualTo("/problemas/cliente-nao-encontrado");
		}
		assertThat(recusa(api.anexar(proprietario, "/api/processos/" + UUID.randomUUID(), "a.pdf", PDF, null),
				HttpStatus.NOT_FOUND)).isEqualTo("/problemas/processo-nao-encontrado");
		assertThat(recusa(api.obter(proprietario, "/api/financeiro/contratos/" + UUID.randomUUID() + "/documentos"),
				HttpStatus.NOT_FOUND)).isEqualTo("/problemas/contrato-nao-encontrado");
		// O documento continua lá, intacto.
		assertThat(api.obter(proprietario, cliente + "/documentos/" + documento + "/conteudo").getResponse()
				.getContentAsByteArray()).isEqualTo(PDF);
	}

	private static String recusa(MvcTestResult resposta, HttpStatus status) {
		assertThat(resposta).hasStatus(status);
		return campo(resposta, "$.type");
	}

	/** Arquivos do escritório no armazenamento em disco, sem os temporários. */
	private List<Path> arquivosDoEscritorio() {
		Path pasta = ARMAZENAMENTO.resolve(escritorio.escritorioId().toString());
		if (!Files.isDirectory(pasta)) {
			return List.of();
		}
		try (Stream<Path> arquivos = Files.list(pasta)) {
			return arquivos.filter(arquivo -> !arquivo.getFileName().toString().endsWith(".parcial")).toList();
		}
		catch (IOException excecao) {
			throw new IllegalStateException(excecao);
		}
	}

	private static byte[] texto(int tamanho) {
		byte[] conteudo = new byte[tamanho];
		Arrays.fill(conteudo, (byte) 'a');
		return conteudo;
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
