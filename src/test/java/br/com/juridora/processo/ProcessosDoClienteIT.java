package br.com.juridora.processo;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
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
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * HU17 – processos de um cliente pela API, com PostgreSQL real e a aplicação conectada como
 * {@code app_user} (RLS valendo).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ProcessosDoClienteIT {

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	String proprietario;

	UUID ana;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		proprietario = api.token(api.cadastrarEscritorio().email());
		ana = api.cliente(proprietario);
	}

	@Test
	void listaSoOsProcessosDoClienteEmTodoStatusDoMaisRecente() {
		UUID bruno = api.cliente(proprietario);
		UUID primeiro = processoCom(ana);
		UUID compartilhado = processoCom(ana, bruno);
		processoCom(bruno);
		api.processo(proprietario);
		UUID desativado = processoCom(ana);
		api.acionar(proprietario, "/api/processos/" + desativado + "/desativar");

		MvcTestResult lista = api.obter(proprietario, processosDe(ana));

		assertThat(lista).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<String>>read(corpo(lista), "$.content[*].id")).containsExactly(
				desativado.toString(), compartilhado.toString(), primeiro.toString());
		assertThat(campo(lista, "$.page.totalElements")).isEqualTo("3");
		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario, processosDe(bruno))), "$.content[*].id"))
				.hasSize(2).contains(compartilhado.toString());
	}

	@Test
	void filtraPorStatusEBuscaComoNaListaDeProcessos() {
		UUID ativo = processoCom(ana);
		UUID suspenso = processoCom(ana);
		api.acionar(proprietario, "/api/processos/" + suspenso + "/suspender");

		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario, processosDe(ana) + "?status=SUSPENSO")),
				"$.content[*].id")).containsExactly(suspenso.toString());
		String numero = campo(api.obter(proprietario, "/api/processos/" + ativo), "$.numeroCnj");
		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario,
				processosDe(ana) + "?busca=" + numero.substring(0, 15))), "$.content[*].id"))
				.containsExactly(ativo.toString());
		assertThat(api.obter(proprietario, processosDe(ana) + "?status=QUALQUER")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void clienteSemProcessosOuDesativadoResponde200() {
		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario, processosDe(ana))), "$.content")).isEmpty();

		UUID processo = processoCom(ana);
		api.acionar(proprietario, "/api/clientes/" + ana + "/desativar");

		MvcTestResult lista = api.obter(proprietario, processosDe(ana));
		assertThat(lista).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<String>>read(corpo(lista), "$.content[*].id")).containsExactly(processo.toString());
	}

	@Test
	void desvincularTiraOProcessoDaLista() {
		UUID processo = processoCom(ana);

		api.definirClientes(proprietario, processo);

		assertThat(JsonPath.<List<String>>read(corpo(api.obter(proprietario, processosDe(ana))), "$.content")).isEmpty();
	}

	@Test
	void clienteInexistenteOuDeOutroEscritorioResponde404() {
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID doOutro = api.cliente(outro);
		UUID processoDoOutro = api.processo(outro);
		api.definirClientes(outro, processoDoOutro, doOutro);

		for (UUID cliente : List.of(doOutro, UUID.randomUUID())) {
			MvcTestResult resposta = api.obter(proprietario, processosDe(cliente));
			assertThat(resposta).hasStatus(HttpStatus.NOT_FOUND);
			assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/cliente-nao-encontrado");
		}
	}

	// ---------------------------------------------------------------------- apoio

	private UUID processoCom(UUID... clientes) {
		UUID processo = api.processo(proprietario);
		assertThat(api.definirClientes(proprietario, processo, clientes)).hasStatus(HttpStatus.OK);
		return processo;
	}

	private static String processosDe(UUID cliente) {
		return "/api/clientes/" + cliente + "/processos";
	}

}
