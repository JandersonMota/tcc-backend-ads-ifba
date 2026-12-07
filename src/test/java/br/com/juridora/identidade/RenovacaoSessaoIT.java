package br.com.juridora.identidade;

import static br.com.juridora.ApoioApi.campo;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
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
 * ADR-018 – renovação deslizante da sessão pela API, com PostgreSQL real e RLS. O limite
 * da duração máxima fica no {@code RenovarSessaoServicoTest}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RenovacaoSessaoIT {

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
	}

	@Test
	void renovarDevolveTokenNovoEOAntigoDeixaDeValer() {
		Cadastro cadastro = api.cadastrarEscritorio();
		String antigo = api.token(cadastro.email());

		MvcTestResult resposta = api.renovar(antigo);

		assertThat(resposta).hasStatus(HttpStatus.OK);
		String novo = campo(resposta, "$.token");
		assertThat(novo).isNotEqualTo(antigo);
		assertThat(campo(resposta, "$.tipo")).isEqualTo("Bearer");
		assertThat(JsonPath.<Integer>read(ApoioApi.corpo(resposta), "$.expiraEm")).isEqualTo(900);
		assertThat(api.perfil(novo)).hasStatus(HttpStatus.OK);
		assertThat(api.perfil(antigo)).hasStatus(HttpStatus.UNAUTHORIZED);
		assertThat(claim(novo, "$.auth_time")).isEqualTo(claim(antigo, "$.auth_time"));
		assertThat(claim(novo, "$.tenant_id")).isEqualTo(cadastro.escritorioId().toString());
	}

	@Test
	void oMesmoTokenNaoRenovaDuasVezes() {
		String token = api.token(api.cadastrarEscritorio().email());
		api.renovar(token);

		MvcTestResult deNovo = api.renovar(token);

		assertThat(deNovo).hasStatus(HttpStatus.UNAUTHORIZED);
		assertThat(campo(deNovo, "$.type")).isEqualTo("/problemas/nao-autenticado");
	}

	@Test
	void oTokenRenovadoTambemRenova() {
		String token = api.token(api.cadastrarEscritorio().email());
		String segundo = campo(api.renovar(token), "$.token");

		MvcTestResult terceiro = api.renovar(segundo);

		assertThat(terceiro).hasStatus(HttpStatus.OK);
		assertThat(api.perfil(campo(terceiro, "$.token"))).hasStatus(HttpStatus.OK);
	}

	@Test
	void renovarRelePermissoes() {
		Cadastro cadastro = api.cadastrarEscritorio();
		String proprietario = api.token(cadastro.email());
		String email = "membro-" + UUID.randomUUID() + "@exemplo.com";
		UUID membro = api.membro(proprietario, email, "Usuário");
		String token = api.token(email);
		assertThat(api.definirPermissoesIndividuais(proprietario, membro, List.of("CLIENTE_CRIAR"), List.of()))
				.hasStatus(HttpStatus.OK);

		String renovado = campo(api.renovar(token), "$.token");

		assertThat(JsonPath.<List<String>>read(payload(token), "$.permissoes")).doesNotContain("CLIENTE_CRIAR");
		assertThat(JsonPath.<List<String>>read(payload(renovado), "$.permissoes")).contains("CLIENTE_CRIAR");
	}

	@Test
	void tokenEncerradoNaoRenova() {
		String token = api.token(api.cadastrarEscritorio().email());
		api.sair(token);

		assertThat(api.renovar(token)).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	@Test
	void renovarSemTokenResponde401() {
		assertThat(mvc.post().uri("/api/autenticacao/renovar").exchange()).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	private static String claim(String token, String caminho) {
		return String.valueOf(JsonPath.<Object>read(payload(token), caminho));
	}

	private static String payload(String token) {
		return new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
	}

}
