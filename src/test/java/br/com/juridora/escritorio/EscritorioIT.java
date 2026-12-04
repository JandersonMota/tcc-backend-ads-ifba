package br.com.juridora.escritorio;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.emailUnico;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import br.com.juridora.ApoioApi;
import br.com.juridora.ApoioApi.Cadastro;
import br.com.juridora.TestcontainersConfiguration;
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
 * HU05 – consulta ({@code GET /api/escritorio}, o {@code Location} do cadastro) e alteração ({@code PUT},
 * só o proprietário) do escritório do usuário autenticado, com PostgreSQL real e RLS valendo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class EscritorioIT {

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

	// CT205
	@Test
	void proprietarioVeOEscritorioOPlanoEOsLimites() {
		MvcTestResult resposta = api.obter(proprietario, "/api/escritorio");

		assertThat(resposta).hasStatus(HttpStatus.OK);
		assertThat(campo(resposta, "$.id")).isEqualTo(escritorio.escritorioId().toString());
		assertThat(campo(resposta, "$.nome")).isEqualTo("Escritório " + escritorio.email());
		assertThat(campo(resposta, "$.plano")).isEqualTo("FREE");
		assertThat(campo(resposta, "$.ativo")).isEqualTo("true");
		assertThat(campo(resposta, "$.cadastradoEm")).isNotEqualTo("null");
		assertThat(campo(resposta, "$.limites.usuariosAtivos")).isEqualTo("2");
		assertThat(campo(resposta, "$.limites.clientes")).isEqualTo("50");
		assertThat(campo(resposta, "$.limites.processos")).isEqualTo("50");
		assertThat(campo(resposta, "$.limites.armazenamentoBytes")).isEqualTo(String.valueOf(1024L * 1024 * 1024));
	}

	// CT206
	@Test
	void qualquerUsuarioVeSoOProprioEscritorioESemTokenRecebe401() {
		String email = emailUnico();
		api.membro(proprietario, email, "Usuário");
		String membro = api.token(email);
		Cadastro outro = api.cadastrarEscritorio();

		assertThat(campo(api.obter(membro, "/api/escritorio"), "$.id"))
				.isEqualTo(escritorio.escritorioId().toString());
		assertThat(campo(api.obter(api.token(outro.email()), "/api/escritorio"), "$.id"))
				.isEqualTo(outro.escritorioId().toString());
		assertThat(mvc.get().uri("/api/escritorio").exchange()).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	// CT207
	@Test
	void proprietarioRenomeiaOEscritorioEAMudancaFicaNaAuditoria() {
		Cadastro outro = api.cadastrarEscritorio();
		String nomeOriginal = "Escritório " + escritorio.email();

		MvcTestResult resposta = api.alterar(proprietario, "/api/escritorio", """
				{"nome": "  Silva & Souza Advogados  "}""");
		// Mesmo nome: não muda nada nem gera registro.
		assertThat(api.alterar(proprietario, "/api/escritorio", """
				{"nome": "Silva & Souza Advogados"}""")).hasStatus(HttpStatus.OK);

		assertThat(resposta).hasStatus(HttpStatus.OK);
		assertThat(campo(resposta, "$.id")).isEqualTo(escritorio.escritorioId().toString());
		assertThat(campo(resposta, "$.nome")).isEqualTo("Silva & Souza Advogados");
		assertThat(campo(resposta, "$.plano")).isEqualTo("FREE");
		assertThat(campo(resposta, "$.limites.clientes")).isEqualTo("50");
		assertThat(campo(api.obter(proprietario, "/api/escritorio"), "$.nome")).isEqualTo("Silva & Souza Advogados");
		assertThat(campo(api.obter(api.token(outro.email()), "/api/escritorio"), "$.nome"))
				.isEqualTo("Escritório " + outro.email());

		List<Map<String, Object>> registros = api.registrosDeAuditoria(proprietario,
				"entidade=ESCRITORIO&acao=ESCRITORIO_ALTERADO", 1);
		assertThat(registros).hasSize(1);
		assertThat(registros.get(0).get("entidadeId")).isEqualTo(escritorio.escritorioId().toString());
		assertThat(registros.get(0).get("usuarioId")).isEqualTo(escritorio.usuarioId().toString());
		assertThat(registros.get(0).get("antes")).isEqualTo(Map.of("nome", nomeOriginal));
		assertThat(registros.get(0).get("depois")).isEqualTo(Map.of("nome", "Silva & Souza Advogados"));
	}

	// CT208
	@Test
	void soOProprietarioAlteraEONomeEValidado() {
		String email = emailUnico();
		api.membro(proprietario, email, "Gerente");
		String gerente = api.token(email);

		MvcTestResult semPermissao = api.alterar(gerente, "/api/escritorio", """
				{"nome": "Tomado"}""");
		assertThat(semPermissao).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(campo(semPermissao, "$.type")).isEqualTo("/problemas/sem-permissao");
		assertThat(api.alterar(proprietario, "/api/escritorio", """
				{"nome": "   "}""")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(api.alterar(proprietario, "/api/escritorio", """
				{"nome": "%s"}""".formatted("x".repeat(201)))).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(mvc.put().uri("/api/escritorio").contentType("application/json").content("""
				{"nome": "Anônimo"}""").exchange()).hasStatus(HttpStatus.UNAUTHORIZED);
		assertThat(campo(api.obter(proprietario, "/api/escritorio"), "$.nome"))
				.isEqualTo("Escritório " + escritorio.email());
	}

}
