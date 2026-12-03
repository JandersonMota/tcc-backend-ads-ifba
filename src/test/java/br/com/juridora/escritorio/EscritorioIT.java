package br.com.juridora.escritorio;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.emailUnico;
import static org.assertj.core.api.Assertions.assertThat;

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
 * HU05 – consulta do escritório do usuário autenticado ({@code GET /api/escritorio}, o
 * {@code Location} do cadastro), com PostgreSQL real e RLS valendo.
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

}
