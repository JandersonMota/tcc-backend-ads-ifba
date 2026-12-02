package br.com.juridora.atividade;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.emailUnico;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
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
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * HU28 – equipes e delegação de atividades a equipes, com PostgreSQL real e os grupos padrão. A
 * atividade delegada só à equipe fica na fila dela, sem responsável, até um membro assumi-la.
 */
@SpringBootTest(properties = "juridora.planos.free.usuarios-ativos=10")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class EquipesIT {

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	Cadastro escritorio;

	String proprietario;

	String helenaToken;

	UUID helena;

	UUID joao;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		escritorio = api.cadastrarEscritorio();
		proprietario = api.token(escritorio.email());
		String email = emailUnico();
		helena = api.membro(proprietario, email, "Usuário");
		helenaToken = api.token(email);
		joao = api.membro(proprietario, emailUnico(), "Advogado");
	}

	// ------------------------------------------------------------------ equipes

	@Test
	void criaEditaDefineMembrosEListaEmOrdemDeNome() {
		MvcTestResult criada = api.criarEquipe(proprietario, "Trabalhista", helena);
		assertThat(criada).hasStatus(HttpStatus.CREATED);
		String id = campo(criada, "$.id");
		assertThat(campo(criada, "$.membros[0].id")).isEqualTo(helena.toString());
		api.equipe(proprietario);

		MvcTestResult editada = api.alterar(proprietario, "/api/equipes/" + id, """
				{"nome": "Cível", "descricao": "Varas cíveis"}""");
		assertThat(editada).hasStatus(HttpStatus.OK);
		assertThat(campo(editada, "$.descricao")).isEqualTo("Varas cíveis");

		MvcTestResult membros = api.alterar(proprietario, "/api/equipes/" + id + "/membros", """
				{"membroIds": ["%s", "%s"]}""".formatted(helena, joao));
		assertThat(membros).hasStatus(HttpStatus.OK);
		List<String> ids = JsonPath.read(ApoioApi.corpo(membros), "$.membros[*].id");
		assertThat(ids).containsExactlyInAnyOrder(helena.toString(), joao.toString());

		// Quem só vê as atividades também vê as equipes.
		MvcTestResult lista = api.obter(helenaToken, "/api/equipes");
		assertThat(lista).hasStatus(HttpStatus.OK);
		List<String> nomes = JsonPath.read(ApoioApi.corpo(lista), "$[*].nome");
		assertThat(nomes).hasSize(2).first().isEqualTo("Cível");
	}

	@Test
	void nomeRepetidoSemDiferenciarMaiusculasResponde409() {
		api.criarEquipe(proprietario, "Trabalhista");

		MvcTestResult repetida = api.criarEquipe(proprietario, "TRABALHISTA");

		assertThat(repetida).hasStatus(HttpStatus.CONFLICT);
		assertThat(campo(repetida, "$.type")).isEqualTo("/problemas/equipe-ja-existe");
		// Outro escritório pode usar o mesmo nome.
		String outro = api.token(api.cadastrarEscritorio().email());
		assertThat(api.criarEquipe(outro, "Trabalhista")).hasStatus(HttpStatus.CREATED);
	}

	@Test
	void membroNovoDesativadoDeOutroEscritorioOuInexistenteResponde422EQuemJaEraFica() {
		UUID equipe = api.equipe(proprietario, joao);
		api.acionar(proprietario, "/api/usuarios/" + joao + "/desativar");
		UUID saiu = api.membro(proprietario, emailUnico(), "Usuário");
		api.acionar(proprietario, "/api/usuarios/" + saiu + "/desativar");
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID deOutroEscritorio = api.membro(outro, emailUnico(), "Advogado");

		for (UUID recusado : List.of(saiu, deOutroEscritorio, UUID.randomUUID())) {
			MvcTestResult resposta = api.alterar(proprietario, "/api/equipes/" + equipe + "/membros", """
					{"membroIds": ["%s", "%s"]}""".formatted(joao, recusado));
			assertThat(resposta).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
			assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/membro-nao-vinculavel");
		}
		MvcTestResult mantido = api.alterar(proprietario, "/api/equipes/" + equipe + "/membros", """
				{"membroIds": ["%s", "%s"]}""".formatted(joao, helena));
		assertThat(mantido).hasStatus(HttpStatus.OK);
		assertThat(JsonPath.<List<Boolean>>read(ApoioApi.corpo(mantido), "$.membros[*].ativo"))
				.containsExactlyInAnyOrder(true, false);
	}

	@Test
	void soQuemTemEquipeGerenciarAlteraEquipes() {
		String gerente = tokenDoGrupo("Gerente");
		String advogado = tokenDoGrupo("Advogado");

		assertThat(api.criarEquipe(gerente, "Do gerente")).hasStatus(HttpStatus.CREATED);
		MvcTestResult recusada = api.criarEquipe(advogado, "Do advogado");
		assertThat(recusada).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(campo(recusada, "$.type")).isEqualTo("/problemas/sem-permissao");
	}

	// --------------------------------------------------------- delegar e assumir

	@Test
	void delegadaAEquipeFicaNaFilaEUmMembroAAssumeSemATIVIDADE_DELEGAR() {
		UUID equipe = api.equipe(proprietario, helena, joao);
		UUID atividade = api.atividade(proprietario);

		MvcTestResult delegada = api.delegar(proprietario, atividade, null, equipe);
		assertThat(delegada).hasStatus(HttpStatus.OK);
		assertThat(campo(delegada, "$.equipeId")).isEqualTo(equipe.toString());
		assertThat(JsonPath.<Object>read(ApoioApi.corpo(delegada), "$.responsavelId")).isNull();

		// A fila das minhas equipes.
		MvcTestResult fila = api.obter(helenaToken, "/api/atividades?equipe=minhas&responsavel=nenhum");
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(fila), "$.content[*].id"))
				.containsExactly(atividade.toString());

		// Helena (grupo Usuário) não tem ATIVIDADE_DELEGAR, mas é membro.
		MvcTestResult assumida = api.assumir(helenaToken, atividade);
		assertThat(assumida).hasStatus(HttpStatus.OK);
		assertThat(campo(assumida, "$.responsavelId")).isEqualTo(helena.toString());
		assertThat(campo(assumida, "$.equipeId")).isEqualTo(equipe.toString());
		assertThat(api.assumir(helenaToken, atividade)).hasStatus(HttpStatus.OK);

		// Assumida, sai da fila, entra em "minhas atividades" e a responsável muda o status (HU20).
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(api.obter(helenaToken,
				"/api/atividades?equipe=minhas&responsavel=nenhum")), "$.content")).isEmpty();
		assertThat(JsonPath.<List<String>>read(ApoioApi.corpo(api.obter(helenaToken,
				"/api/atividades?responsavel=eu&equipe=" + equipe)), "$.content[*].id"))
				.containsExactly(atividade.toString());
		assertThat(api.acionar(helenaToken, "/api/atividades/" + atividade + "/iniciar")).hasStatus(HttpStatus.OK);

		// Outro membro não a toma: passá-la adiante é delegar.
		MvcTestResult tomada = api.assumir(api.token(emailDe(joao)), atividade);
		assertThat(tomada).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(tomada, "$.type")).isEqualTo("/problemas/atividade-nao-assumivel");
	}

	@Test
	void quemNaoEMembroNaoAssumeEAtividadeSemEquipeNaoEAssumivel() {
		UUID equipe = api.equipe(proprietario, joao);
		UUID atividade = api.atividade(proprietario);
		api.delegar(proprietario, atividade, null, equipe);

		MvcTestResult foraDaEquipe = api.assumir(helenaToken, atividade);
		assertThat(foraDaEquipe).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(campo(foraDaEquipe, "$.type")).isEqualTo("/problemas/sem-permissao");

		MvcTestResult semEquipe = api.assumir(helenaToken, api.atividade(proprietario));
		assertThat(semEquipe).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(semEquipe, "$.type")).isEqualTo("/problemas/atividade-nao-assumivel");
	}

	@Test
	void delegaAUmMembroDaEquipeEDelegarSoAoUsuarioTiraDaEquipe() {
		UUID equipe = api.equipe(proprietario, joao);
		UUID atividade = api.atividade(proprietario);

		MvcTestResult foraDaEquipe = api.delegar(proprietario, atividade, helena, equipe);
		assertThat(foraDaEquipe).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(foraDaEquipe, "$.type")).isEqualTo("/problemas/responsavel-fora-da-equipe");

		MvcTestResult aoMembro = api.delegar(proprietario, atividade, joao, equipe);
		assertThat(aoMembro).hasStatus(HttpStatus.OK);
		assertThat(campo(aoMembro, "$.responsavelId")).isEqualTo(joao.toString());
		assertThat(campo(aoMembro, "$.equipeId")).isEqualTo(equipe.toString());

		MvcTestResult soAoUsuario = api.delegar(proprietario, atividade, helena);
		assertThat(JsonPath.<Object>read(ApoioApi.corpo(soAoUsuario), "$.equipeId")).isNull();
		assertThat(api.delegar(proprietario, atividade, null, null)).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void equipeSemMembroAtivoOuDeOutroEscritorioNaoRecebe() {
		UUID vazia = api.equipe(proprietario);
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID deOutroEscritorio = api.equipe(outro, api.membro(outro, emailUnico(), "Advogado"));
		UUID atividade = api.atividade(proprietario);

		for (UUID recusada : List.of(vazia, deOutroEscritorio, UUID.randomUUID())) {
			MvcTestResult resposta = api.delegar(proprietario, atividade, null, recusada);
			assertThat(resposta).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
			assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/equipe-nao-delegavel");
		}
		assertThat(campo(api.obter(proprietario, "/api/atividades/" + atividade), "$.responsavelId"))
				.isEqualTo(escritorio.usuarioId().toString());
	}

	// ------------------------------------------------------------------- excluir

	@Test
	void equipeComAtividadeNaFilaNaoSaiEAsAssumidasPerdemAEquipe() {
		UUID equipe = api.equipe(proprietario, helena);
		UUID naFila = api.atividade(proprietario);
		UUID assumida = api.atividade(proprietario);
		api.delegar(proprietario, naFila, null, equipe);
		api.delegar(proprietario, assumida, helena, equipe);

		MvcTestResult recusada = api.excluir(proprietario, "/api/equipes/" + equipe);
		assertThat(recusada).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(campo(recusada, "$.type")).isEqualTo("/problemas/equipe-com-atividades-na-fila");

		api.assumir(helenaToken, naFila);
		assertThat(api.excluir(proprietario, "/api/equipes/" + equipe)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(api.obter(proprietario, "/api/equipes/" + equipe)).hasStatus(HttpStatus.NOT_FOUND);
		for (UUID atividade : List.of(naFila, assumida)) {
			MvcTestResult resposta = api.obter(proprietario, "/api/atividades/" + atividade);
			assertThat(JsonPath.<Object>read(ApoioApi.corpo(resposta), "$.equipeId")).isNull();
			assertThat(campo(resposta, "$.responsavelId")).isEqualTo(helena.toString());
		}
	}

	// ------------------------------------------------------------------ auditoria

	@Test
	void equipeEDelegacaoFicamNaAuditoria() {
		MvcTestResult criada = api.criarEquipe(proprietario, "Trabalhista", helena);
		UUID equipe = UUID.fromString(campo(criada, "$.id"));
		api.alterar(proprietario, "/api/equipes/" + equipe, "{\"nome\": \"Cível\"}");
		api.alterar(proprietario, "/api/equipes/" + equipe + "/membros", """
				{"membroIds": ["%s"]}""".formatted(joao));
		api.alterar(proprietario, "/api/equipes/" + equipe + "/membros", """
				{"membroIds": ["%s"]}""".formatted(helena));
		UUID atividade = api.atividade(proprietario);
		api.delegar(proprietario, atividade, null, equipe);
		api.assumir(helenaToken, atividade);

		List<Map<String, Object>> daEquipe = api.registrosDeAuditoria(proprietario,
				"entidade=EQUIPE&entidadeId=" + equipe, 4);
		assertThat(daEquipe).extracting(registro -> registro.get("acao")).containsExactly(
				"EQUIPE_MEMBROS_ALTERADOS", "EQUIPE_MEMBROS_ALTERADOS", "EQUIPE_ALTERADA", "EQUIPE_CRIADA");
		assertThat(daEquipe.get(2).get("antes")).isEqualTo(Map.of("nome", "Trabalhista"));
		assertThat(daEquipe.get(2).get("depois")).isEqualTo(Map.of("nome", "Cível"));

		List<Map<String, Object>> daAtividade = api.registrosDeAuditoria(proprietario,
				"entidade=ATIVIDADE&entidadeId=" + atividade, 3);
		assertThat(daAtividade).extracting(registro -> registro.get("acao"))
				.containsExactly("ATIVIDADE_ASSUMIDA", "ATIVIDADE_DELEGADA", "ATIVIDADE_CRIADA");
		assertThat(daAtividade.get(0).get("usuarioId")).isEqualTo(helena.toString());
		Map<String, Object> paraAFila = new HashMap<>();
		paraAFila.put("responsavelId", null);
		paraAFila.put("equipeId", equipe.toString());
		assertThat(daAtividade.get(1).get("depois")).isEqualTo(paraAFila);
	}

	private String tokenDoGrupo(String grupo) {
		String email = emailUnico();
		api.membro(proprietario, email, grupo);
		return api.token(email);
	}

	private String emailDe(UUID usuario) {
		return campo(api.obter(proprietario, "/api/usuarios/" + usuario), "$.email");
	}

}
