package br.com.juridora.atividade;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.corpo;
import static br.com.juridora.ApoioApi.emailUnico;
import static org.assertj.core.api.Assertions.assertThat;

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
 * HU21 – "minhas atividades" e os filtros por responsável, status e prioridade pela API, com
 * PostgreSQL real: por padrão só as pendentes, do prazo mais próximo e, no mesmo prazo, da
 * prioridade mais alta.
 */
@SpringBootTest(properties = "juridora.planos.free.usuarios-ativos=10")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MinhasAtividadesIT {

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	Cadastro escritorio;

	String proprietario;

	String helena;

	UUID helenaId;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		escritorio = api.cadastrarEscritorio();
		proprietario = api.token(escritorio.email());
		String email = emailUnico();
		helenaId = api.membro(proprietario, email, "Advogado");
		helena = api.token(email);
	}

	@Test
	void minhasAtividadesSaoAsQueEstaoComigo() {
		String minha = criar(helena, "Minha", "MEDIA", null);
		String delegadaAMim = criar(proprietario, "Delegada", "MEDIA", null);
		api.delegar(proprietario, UUID.fromString(delegadaAMim), helenaId);
		String doProprietario = criar(proprietario, "Do proprietário", "MEDIA", null);
		String delegadaPorMim = criar(helena, "Passei adiante", "MEDIA", null);
		api.delegar(helena, UUID.fromString(delegadaPorMim), escritorio.usuarioId());

		assertThat(ids(helena, "?responsavel=eu")).containsExactlyInAnyOrder(minha, delegadaAMim);
		assertThat(ids(proprietario, "?responsavel=eu")).containsExactlyInAnyOrder(doProprietario, delegadaPorMim);
		// O gerente acompanha o que delegou pelo ID do responsável.
		assertThat(ids(proprietario, "?responsavel=" + helenaId)).containsExactlyInAnyOrder(minha, delegadaAMim);
		assertThat(ids(proprietario, "")).hasSize(4);
	}

	@Test
	void ordenaPorPrazoComSemPrazoNoFimEPrioridadeNoMesmoPrazo() {
		String semPrazo = criar(helena, "Sem prazo", "ALTA", null);
		String depois = criar(helena, "Depois", "ALTA", "2026-12-20");
		String baixa = criar(helena, "Baixa", "BAIXA", "2026-12-10");
		String alta = criar(helena, "Alta", "ALTA", "2026-12-10");
		String media = criar(helena, "Média", "MEDIA", "2026-12-10");

		assertThat(ids(helena, "?responsavel=eu")).containsExactly(alta, media, baixa, depois, semPrazo);
		// sort explícito troca a ordem padrão.
		assertThat(ids(helena, "?responsavel=eu&sort=titulo,asc")).containsExactly(alta, baixa, depois, media,
				semPrazo);
	}

	@Test
	void porPadraoSoPendentesEStatusAceitaVariosValores() {
		String aFazer = criar(helena, "A fazer", "MEDIA", null);
		String emAndamento = criar(helena, "Em andamento", "MEDIA", null);
		acao(emAndamento, "iniciar");
		String bloqueada = criar(helena, "Bloqueada", "MEDIA", null);
		acao(bloqueada, "bloquear");
		String concluida = criar(helena, "Concluída", "MEDIA", null);
		acao(concluida, "iniciar");
		acao(concluida, "concluir");
		String cancelada = criar(helena, "Cancelada", "MEDIA", null);
		acao(cancelada, "cancelar");

		assertThat(ids(helena, "?responsavel=eu")).containsExactlyInAnyOrder(aFazer, emAndamento, bloqueada);
		assertThat(ids(helena, "?responsavel=eu&status=CONCLUIDA&status=CANCELADA"))
				.containsExactlyInAnyOrder(concluida, cancelada);
		assertThat(ids(helena, "?responsavel=eu&status=EM_ANDAMENTO,BLOQUEADA"))
				.containsExactlyInAnyOrder(emAndamento, bloqueada);
		assertThat(ids(helena, "?responsavel=eu&status=A_FAZER,EM_ANDAMENTO,CONCLUIDA,REFAZER,BLOQUEADA,CANCELADA"))
				.hasSize(5);
	}

	@Test
	void filtraPorPrioridadeCombinandoComOsDemais() {
		String alta = criar(helena, "Alta", "ALTA", null);
		String baixa = criar(helena, "Baixa", "BAIXA", null);
		criar(helena, "Média", "MEDIA", null);
		String altaDoProprietario = criar(proprietario, "Alta do proprietário", "ALTA", null);

		assertThat(ids(helena, "?responsavel=eu&prioridade=ALTA")).containsExactly(alta);
		assertThat(ids(helena, "?responsavel=eu&prioridade=ALTA&prioridade=BAIXA")).containsExactly(alta, baixa);
		assertThat(ids(helena, "?prioridade=ALTA")).containsExactly(altaDoProprietario, alta);
	}

	@Test
	void valoresInvalidosRespondem400() {
		for (String consulta : List.of("?responsavel=ninguem", "?status=FEITA", "?prioridade=URGENTE")) {
			assertThat(api.obter(helena, "/api/atividades" + consulta)).as(consulta).hasStatus(HttpStatus.BAD_REQUEST);
		}
	}

	@Test
	void responsavelDeOutroEscritorioNaoTrazNada() {
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID doOutro = api.membro(outro, emailUnico(), "Advogado");
		criar(helena, "Minha", "MEDIA", null);

		assertThat(ids(helena, "?responsavel=" + doOutro)).isEmpty();
		assertThat(ids(outro, "?responsavel=" + helenaId)).isEmpty();
	}

	// ---------------------------------------------------------------------- apoio

	private String criar(String token, String titulo, String prioridade, String prazo) {
		MvcTestResult resposta = api.postar(token, "/api/atividades", """
				{"titulo": "%s", "prioridade": "%s", "prazo": %s}""".formatted(titulo, prioridade,
				prazo == null ? "null" : "\"" + prazo + "\""));
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return campo(resposta, "$.id");
	}

	private void acao(String id, String verbo) {
		assertThat(api.acionar(helena, "/api/atividades/" + id + "/" + verbo)).hasStatus(HttpStatus.OK);
	}

	private List<String> ids(String token, String consulta) {
		MvcTestResult lista = api.obter(token, "/api/atividades" + consulta);
		assertThat(lista).hasStatus(HttpStatus.OK);
		return JsonPath.read(corpo(lista), "$.content[*].id");
	}

}
