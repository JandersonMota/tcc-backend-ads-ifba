package br.com.juridora.compartilhado;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import br.com.juridora.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * A especificação OpenAPI gera o cliente TypeScript do frontend: cada operação tem um
 * {@code operationId} único e legível (método do controller, mais o recurso quando o
 * nome se repete), sem a numeração do SpringDoc nem a extensão interna; e as respostas têm
 * o tipo real (JSON ou binário), não {@code *}{@code /*}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DocumentacaoApiIT {

	@Autowired
	MockMvcTester mvc;

	@Test
	void operationIdsSaoUnicosELegiveis() throws UnsupportedEncodingException {
		String especificacao = especificacao();
		List<String> ids = JsonPath.read(especificacao, "$.paths.*.*.operationId");

		assertThat(ids).isNotEmpty().doesNotHaveDuplicates().allSatisfy(id -> assertThat(id).matches("[a-z][A-Za-z]*"));
		assertThat(ids).contains("cadastrarEscritorio", "buscarProcesso", "listarDocumentosDoCliente", "entrar",
				"consultarPerfil");
		assertThat(especificacao).doesNotContain("x-recurso");
	}

	@Test
	void respostasTemOTipoReal() throws UnsupportedEncodingException {
		String especificacao = especificacao();

		assertThat(especificacao).doesNotContain("\"*/*\"");
		assertThat(JsonPath.<Map<String, Object>>read(especificacao,
				"$.paths['/api/processos/{id}'].get.responses['200'].content")).containsOnlyKeys("application/json");
		assertThat(JsonPath.<Map<String, Object>>read(especificacao,
				"$.paths['/api/portabilidade/solicitacoes/{id}/arquivo'].get.responses['200'].content"))
			.containsOnlyKeys("application/octet-stream");
	}

	private String especificacao() throws UnsupportedEncodingException {
		MvcTestResult resposta = mvc.get().uri("/v3/api-docs").exchange();
		assertThat(resposta).hasStatus(HttpStatus.OK);
		return resposta.getResponse().getContentAsString(StandardCharsets.UTF_8);
	}

}
