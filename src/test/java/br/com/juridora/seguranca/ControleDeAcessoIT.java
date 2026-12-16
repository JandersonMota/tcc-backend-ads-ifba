package br.com.juridora.seguranca;

import static br.com.juridora.ApoioApi.campo;
import static br.com.juridora.ApoioApi.cpf;
import static br.com.juridora.ApoioApi.emailUnico;
import static br.com.juridora.ApoioApi.numeroCnj;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import br.com.juridora.ApoioApi;
import br.com.juridora.ApoioApi.Cadastro;
import br.com.juridora.TestcontainersConfiguration;
import br.com.juridora.autorizacao.dominio.modelo.Permissao;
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
 * HU11 – toda ação verifica as permissões do usuário, em todas as rotas protegidas da API,
 * com PostgreSQL real e RLS valendo. Complementa o {@code ControleDeAcessoTest}, que garante
 * que todo endpoint declara uma regra; aqui se confere que a regra é aplicada.
 * <p>
 * Os corpos enviados são válidos: a validação do corpo (400) acontece antes do
 * {@code @PreAuthorize} do controller, e o que se quer medir aqui é a permissão.
 * <p>
 * Cada teste precisa de vários membros; o limite de usuários ativos do plano (RN09, testado
 * no {@code GestaoUsuariosIT}) é elevado só aqui.
 */
@SpringBootTest(properties = "juridora.planos.free.usuarios-ativos=10")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ControleDeAcessoIT {

	@Autowired
	MockMvcTester mvc;

	ApoioApi api;

	String proprietario;

	UUID alvo;

	UUID advogado;

	UUID personalizado;

	UUID clienteAlvo;

	UUID processoAlvo;

	UUID parteAlvo;

	/** Processo só das movimentações: o processoAlvo passa por suspender e desativar nas rotas. */
	UUID processoMovimentado;

	UUID movimentacaoAlvo;

	UUID atividadeAlvo;

	UUID equipeAlvo;

	UUID processoDoHonorario;

	UUID honorarioAlvo;

	UUID contaReceberAlvo;

	UUID contaPagarAlvo;

	UUID receitaAlvo;

	UUID despesaAlvo;

	UUID categoriaAlvo;

	UUID centroCustoAlvo;

	UUID contratoAlvo;

	/** Dono (caminho) → um documento anexado a ele (HU33). */
	Map<String, UUID> documentos;

	@BeforeEach
	void preparar() {
		api = new ApoioApi(mvc);
		Cadastro escritorio = api.cadastrarEscritorio();
		proprietario = api.token(escritorio.email());
		alvo = api.membro(proprietario, emailUnico(), "Advogado");
		advogado = api.grupo(proprietario, "Advogado");
		personalizado = api.grupoPersonalizado(proprietario, "Recepção");
		clienteAlvo = api.cliente(proprietario);
		processoAlvo = api.processo(proprietario);
		parteAlvo = api.parte(proprietario, processoAlvo);
		processoMovimentado = api.processo(proprietario);
		movimentacaoAlvo = api.movimentacao(proprietario, processoMovimentado);
		atividadeAlvo = api.atividade(proprietario);
		equipeAlvo = api.equipe(proprietario, alvo);
		processoDoHonorario = api.processoCom(proprietario, clienteAlvo);
		honorarioAlvo = UUID.fromString(
				campo(api.registrarHonorario(proprietario, clienteAlvo, processoDoHonorario, "1500"), "$.id"));
		contaReceberAlvo = UUID.fromString(
				campo(api.registrarContaReceber(proprietario, clienteAlvo, null, "500", "2026-12-10"), "$.id"));
		contaPagarAlvo = api.contaPagar(proprietario);
		receitaAlvo = api.lancamento(proprietario, "receitas");
		despesaAlvo = api.lancamento(proprietario, "despesas");
		categoriaAlvo = api.categoria(proprietario, "RECEITA");
		centroCustoAlvo = api.centroCusto(proprietario);
		contratoAlvo = UUID.fromString(campo(
				api.registrarContrato(proprietario, clienteAlvo, null, "12000", "2026-01-01", null), "$.id"));
		documentos = new LinkedHashMap<>();
		for (String dono : List.of("/api/clientes/" + api.cliente(proprietario), "/api/processos/" + api.processo(proprietario),
				"/api/atividades/" + api.atividade(proprietario), CONTRATOS + "/" + api.contrato(proprietario))) {
			documentos.put(dono, api.documento(proprietario, dono));
		}
	}

	/** Rota protegida, a regra que ela exige e uma chamada válida com o token informado. */
	record Rota(String descricao, String regra, Function<String, MvcTestResult> chamada) {

		MvcTestResult com(String token) {
			return chamada.apply(token);
		}

	}

	private static final String PROPRIETARIO = "hasRole('PROPRIETARIO')";

	private static final String CONFIGURAR = "USUARIO_PERMISSOES_CONFIGURAR";

	/** Todas as rotas protegidas da API, na ordem em que podem ser chamadas com sucesso. */
	private List<Rota> rotas() {
		String usuario = "/api/usuarios/" + alvo;
		String grupo = "/api/grupos/" + personalizado;
		String cliente = "/api/clientes/" + clienteAlvo;
		String processo = "/api/processos/" + processoAlvo;
		String honorario = "/api/financeiro/honorarios/" + honorarioAlvo;
		String contaReceber = CONTAS_RECEBER + "/" + contaReceberAlvo;
		String contaPagar = CONTAS_PAGAR + "/" + contaPagarAlvo;
		String receita = "/api/financeiro/receitas/" + receitaAlvo;
		String despesa = "/api/financeiro/despesas/" + despesaAlvo;
		String categoria = "/api/financeiro/categorias/" + categoriaAlvo;
		String centroCusto = "/api/financeiro/centros-custo/" + centroCustoAlvo;
		String contrato = CONTRATOS + "/" + contratoAlvo;
		List<Rota> rotas = new ArrayList<>(List.of(
				new Rota("listar usuários", "USUARIO_VISUALIZAR", t -> api.obter(t, "/api/usuarios")),
				new Rota("buscar usuário", "USUARIO_VISUALIZAR", t -> api.obter(t, usuario)),
				new Rota("listar grupos para cadastrar", "USUARIO_CRIAR", t -> api.obter(t, "/api/grupos")),
				new Rota("listar grupos para trocar", "USUARIO_GRUPO_TROCAR", t -> api.obter(t, "/api/grupos")),
				new Rota("listar grupos para configurar", CONFIGURAR, t -> api.obter(t, "/api/grupos")),
				new Rota("cadastrar usuário", "USUARIO_CRIAR",
						t -> api.cadastrarUsuario(t, emailUnico(), advogado)),
				new Rota("editar usuário", "USUARIO_EDITAR", t -> api.alterar(t, usuario, """
						{"nome": "Alvo", "email": "%s"}""".formatted(emailUnico()))),
				new Rota("trocar grupo", "USUARIO_GRUPO_TROCAR", t -> api.trocarGrupo(t, alvo, advogado)),
				new Rota("desativar usuário", "USUARIO_DESATIVAR", t -> api.acionar(t, usuario + "/desativar")),
				new Rota("reativar usuário", "USUARIO_DESATIVAR", t -> api.acionar(t, usuario + "/reativar")),
				new Rota("catálogo de permissões", CONFIGURAR, t -> api.obter(t, "/api/permissoes")),
				new Rota("detalhar grupo", CONFIGURAR, t -> api.obter(t, grupo)),
				new Rota("criar grupo", CONFIGURAR, t -> api.criarGrupo(t, "Grupo " + UUID.randomUUID())),
				new Rota("renomear grupo", CONFIGURAR, t -> api.alterar(t, grupo, """
						{"nome": "Recepção %s"}""".formatted(UUID.randomUUID()))),
				new Rota("definir permissões", CONFIGURAR,
						t -> api.alterar(t, grupo + "/permissoes", "{\"permissoes\": []}")),
				new Rota("excluir grupo", CONFIGURAR, t -> api.excluir(t, grupo)),
				// Permissões individuais (HU30).
				new Rota("consultar permissões do usuário", CONFIGURAR, t -> api.obter(t, usuario + "/permissoes")),
				new Rota("definir permissões individuais", CONFIGURAR,
						t -> api.definirPermissoesIndividuais(t, alvo, List.of("CLIENTE_CRIAR"), List.of())),
				new Rota("alterar escritório", PROPRIETARIO, t -> api.alterar(t, "/api/escritorio", """
						{"nome": "Escritório renomeado"}""")),
				new Rota("consultar auditoria", "AUDITORIA_VISUALIZAR", t -> api.auditoria(t, "")),
				new Rota("listar clientes", "CLIENTE_VISUALIZAR", t -> api.obter(t, "/api/clientes")),
				new Rota("buscar cliente", "CLIENTE_VISUALIZAR", t -> api.obter(t, cliente)),
				new Rota("cadastrar cliente", "CLIENTE_CRIAR", t -> api.cadastrarCliente(t, "Novo", cpf())),
				new Rota("editar cliente", "CLIENTE_EDITAR", t -> api.alterar(t, cliente, """
						{"tipo": "PF", "nome": "Editado", "documento": "%s", "telefones": ["71999990000"]}""".formatted(cpf()))),
				new Rota("desativar cliente", "CLIENTE_EDITAR", t -> api.acionar(t, cliente + "/desativar")),
				new Rota("reativar cliente", "CLIENTE_EDITAR", t -> api.acionar(t, cliente + "/reativar")),
				// Cliente novo a cada chamada: a exclusão que dá certo não pode tirar o alvo das outras rotas.
				new Rota("excluir cliente", "CLIENTE_EXCLUIR",
						t -> api.excluir(t, "/api/clientes/" + api.cliente(proprietario))),
				new Rota("listar processos", "PROCESSO_VISUALIZAR", t -> api.obter(t, "/api/processos")),
				new Rota("processos do cliente", "PROCESSO_VISUALIZAR", t -> api.obter(t, cliente + "/processos")),
				new Rota("buscar processo", "PROCESSO_VISUALIZAR", t -> api.obter(t, processo)),
				new Rota("cadastrar processo", "PROCESSO_CRIAR", t -> api.cadastrarProcesso(t, numeroCnj())),
				new Rota("editar processo", "PROCESSO_EDITAR", t -> api.alterar(t, processo, """
						{"numeroCnj": "%s"}""".formatted(numeroCnj()))),
				new Rota("suspender processo", "PROCESSO_EDITAR", t -> api.acionar(t, processo + "/suspender")),
				new Rota("desativar processo", "PROCESSO_EDITAR", t -> api.acionar(t, processo + "/desativar")),
				new Rota("reativar processo", "PROCESSO_EDITAR", t -> api.acionar(t, processo + "/reativar")),
				// Processo novo a cada chamada, pelo mesmo motivo do cliente.
				new Rota("excluir processo", "PROCESSO_EXCLUIR",
						t -> api.excluir(t, "/api/processos/" + api.processo(proprietario))),
				new Rota("envolvidos do processo", "PROCESSO_VISUALIZAR", t -> api.obter(t, processo + "/envolvidos")),
				new Rota("definir clientes do processo", "PROCESSO_EDITAR",
						t -> api.definirClientes(t, processoAlvo, clienteAlvo)),
				new Rota("definir advogados do processo", "PROCESSO_EDITAR",
						t -> api.definirAdvogados(t, processoAlvo, alvo)),
				new Rota("listar partes", "PROCESSO_VISUALIZAR", t -> api.obter(t, processo + "/partes")),
				new Rota("adicionar parte", "PROCESSO_EDITAR",
						t -> api.adicionarParte(t, processoAlvo, "Nova", "ATIVO")),
				new Rota("editar parte", "PROCESSO_EDITAR", t -> api.alterar(t, processo + "/partes/" + parteAlvo, """
						{"nome": "Editada", "tipoPessoa": "PF", "polo": "TERCEIRO"}""")),
				// Parte nova a cada chamada, pelo mesmo motivo do cliente.
				new Rota("remover parte", "PROCESSO_EDITAR",
						t -> api.excluir(t, processo + "/partes/" + api.parte(proprietario, processoAlvo))),
				new Rota("listar movimentações", "PROCESSO_VISUALIZAR",
						t -> api.obter(t, movimentacoes())),
				new Rota("buscar movimentação", "PROCESSO_VISUALIZAR",
						t -> api.obter(t, movimentacoes() + "/" + movimentacaoAlvo)),
				new Rota("registrar movimentação", "PROCESSO_EDITAR",
						t -> api.registrarMovimentacao(t, processoMovimentado, "2025-02-01", "Nova")),
				new Rota("editar movimentação", "PROCESSO_EDITAR",
						t -> api.alterar(t, movimentacoes() + "/" + movimentacaoAlvo, """
								{"data": "2025-03-01", "descricao": "Editada"}""")),
				// Movimentação nova a cada chamada, pelo mesmo motivo do cliente.
				new Rota("remover movimentação", "PROCESSO_EDITAR",
						t -> api.excluir(t, movimentacoes() + "/" + api.movimentacao(proprietario, processoMovimentado))),
				// Prazos e audiências (HU27): item novo a cada chamada, para a ação sempre valer.
				new Rota("listar prazos", "PROCESSO_VISUALIZAR", t -> api.obter(t, prazos())),
				new Rota("buscar prazo", "PROCESSO_VISUALIZAR", t -> api.obter(t, prazos() + "/" + prazoNovo())),
				new Rota("agendar prazo", "PROCESSO_EDITAR",
						t -> api.registrarPrazo(t, processoMovimentado, "Novo", "2026-12-31")),
				new Rota("editar prazo", "PROCESSO_EDITAR", t -> api.alterar(t, prazos() + "/" + prazoNovo(), """
						{"descricao": "Editado", "dataFim": "2026-12-30"}""")),
				new Rota("cumprir prazo", "PROCESSO_EDITAR",
						t -> api.acionar(t, prazos() + "/" + prazoNovo() + "/cumprir")),
				new Rota("cancelar prazo", "PROCESSO_EDITAR",
						t -> api.acionar(t, prazos() + "/" + prazoNovo() + "/cancelar")),
				new Rota("reabrir prazo", "PROCESSO_EDITAR",
						t -> api.acionar(t, prazos() + "/" + prazoNovo() + "/reabrir")),
				new Rota("remover prazo", "PROCESSO_EDITAR", t -> api.excluir(t, prazos() + "/" + prazoNovo())),
				new Rota("listar audiências", "PROCESSO_VISUALIZAR", t -> api.obter(t, audiencias())),
				new Rota("buscar audiência", "PROCESSO_VISUALIZAR",
						t -> api.obter(t, audiencias() + "/" + audienciaNova())),
				new Rota("agendar audiência", "PROCESSO_EDITAR",
						t -> api.agendarAudiencia(t, processoMovimentado, "2025-06-10T14:00:00-03:00")),
				new Rota("editar audiência", "PROCESSO_EDITAR",
						t -> api.alterar(t, audiencias() + "/" + audienciaNova(), """
								{"tipo": "UNA", "dataHora": "2025-06-11T14:00:00-03:00"}""")),
				new Rota("realizar audiência", "PROCESSO_EDITAR",
						t -> api.acionar(t, audiencias() + "/" + audienciaNova() + "/realizar")),
				new Rota("cancelar audiência", "PROCESSO_EDITAR",
						t -> api.acionar(t, audiencias() + "/" + audienciaNova() + "/cancelar")),
				new Rota("reabrir audiência", "PROCESSO_EDITAR",
						t -> api.acionar(t, audiencias() + "/" + audienciaNova() + "/reabrir")),
				new Rota("remover audiência", "PROCESSO_EDITAR",
						t -> api.excluir(t, audiencias() + "/" + audienciaNova())),
				new Rota("listar atividades", "ATIVIDADE_VISUALIZAR", t -> api.obter(t, "/api/atividades")),
				new Rota("buscar atividade", "ATIVIDADE_VISUALIZAR", t -> api.obter(t, "/api/atividades/" + atividadeAlvo)),
				new Rota("criar atividade", "ATIVIDADE_CRIAR", t -> api.criarAtividade(t, "Nova", null, null)),
				new Rota("editar atividade", "ATIVIDADE_EDITAR", t -> api.alterar(t, "/api/atividades/" + atividadeAlvo,
						"{\"titulo\": \"Editada\"}")),
				// Atividade nova a cada chamada, pelo mesmo motivo do cliente.
				new Rota("excluir atividade", "ATIVIDADE_EXCLUIR",
						t -> api.excluir(t, "/api/atividades/" + api.atividade(proprietario))),
				new Rota("delegar atividade", "ATIVIDADE_DELEGAR", t -> api.delegar(t, atividadeAlvo, alvo)),
				// Equipes (HU28).
				new Rota("delegar atividade a equipe", "ATIVIDADE_DELEGAR",
						t -> api.delegar(t, api.atividade(proprietario), null, equipeAlvo)),
				new Rota("assumir atividade da equipe", "ATIVIDADE_VISUALIZAR", this::assumirDaFila),
				// Comentários e histórico (HU29).
				new Rota("listar comentários", "ATIVIDADE_VISUALIZAR",
						t -> api.obter(t, "/api/atividades/" + atividadeAlvo + "/comentarios")),
				new Rota("buscar comentário", "ATIVIDADE_VISUALIZAR", t -> api.obter(t,
						"/api/atividades/" + atividadeAlvo + "/comentarios/" + api.comentario(proprietario, atividadeAlvo))),
				new Rota("comentar atividade", "ATIVIDADE_VISUALIZAR",
						t -> api.comentar(t, atividadeAlvo, "Comentário")),
				new Rota("histórico da atividade", "ATIVIDADE_VISUALIZAR",
						t -> api.obter(t, "/api/atividades/" + atividadeAlvo + "/historico")),
				new Rota("listar equipes", "ATIVIDADE_VISUALIZAR", t -> api.obter(t, "/api/equipes")),
				new Rota("buscar equipe", "ATIVIDADE_VISUALIZAR", t -> api.obter(t, "/api/equipes/" + equipeAlvo)),
				new Rota("criar equipe", "EQUIPE_CRIAR", t -> api.criarEquipe(t, "Equipe " + UUID.randomUUID())),
				new Rota("editar equipe", "EQUIPE_EDITAR", t -> api.alterar(t, "/api/equipes/" + equipeAlvo, """
						{"nome": "Equipe %s"}""".formatted(UUID.randomUUID()))),
				new Rota("definir membros da equipe", "EQUIPE_MEMBROS_DEFINIR",
						t -> api.alterar(t, "/api/equipes/" + equipeAlvo + "/membros", """
								{"membroIds": ["%s"]}""".formatted(alvo))),
				// Equipe nova a cada chamada, pelo mesmo motivo do cliente.
				new Rota("excluir equipe", "EQUIPE_EXCLUIR",
						t -> api.excluir(t, "/api/equipes/" + api.equipe(proprietario))),
				// Atividade nova a cada chamada, já no status de onde a ação parte.
				new Rota("iniciar atividade", "ATIVIDADE_EDITAR", t -> acaoDeStatus(t, "iniciar")),
				new Rota("concluir atividade", "ATIVIDADE_EDITAR", t -> acaoDeStatus(t, "concluir", "iniciar")),
				new Rota("reabrir atividade", "ATIVIDADE_EDITAR", t -> acaoDeStatus(t, "reabrir", "iniciar", "concluir")),
				new Rota("retomar atividade", "ATIVIDADE_EDITAR",
						t -> acaoDeStatus(t, "retomar", "iniciar", "concluir", "reabrir")),
				new Rota("bloquear atividade", "ATIVIDADE_EDITAR", t -> acaoDeStatus(t, "bloquear")),
				new Rota("desbloquear atividade", "ATIVIDADE_EDITAR", t -> acaoDeStatus(t, "desbloquear", "bloquear")),
				new Rota("cancelar atividade", "ATIVIDADE_EDITAR", t -> acaoDeStatus(t, "cancelar")),
				new Rota("listar honorários", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, "/api/financeiro/honorarios")),
				new Rota("buscar honorário", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, honorario)),
				new Rota("registrar honorário", "FINANCEIRO_CRIAR",
						t -> api.registrarHonorario(t, clienteAlvo, processoDoHonorario, "100")),
				new Rota("editar honorário", "FINANCEIRO_EDITAR", t -> api.alterar(t, honorario, """
						{"clienteId": "%s", "processoId": "%s", "tipo": "FIXO", "valor": 1750, "descricao": "Editado"}"""
						.formatted(clienteAlvo, processoDoHonorario))),
				// Honorário novo a cada chamada, pelo mesmo motivo do cliente.
				new Rota("excluir honorário", "FINANCEIRO_EXCLUIR",
						t -> api.excluir(t, "/api/financeiro/honorarios/" + api.honorario(proprietario))),
				new Rota("listar contas a receber", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, CONTAS_RECEBER)),
				new Rota("buscar conta a receber", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, contaReceber)),
				new Rota("registrar conta a receber", "FINANCEIRO_CRIAR",
						t -> api.registrarContaReceber(t, clienteAlvo, null, "100", "2026-12-10")),
				new Rota("editar conta a receber", "FINANCEIRO_EDITAR", t -> api.alterar(t, contaReceber, """
						{"clienteId": "%s", "descricao": "Editada", "valor": 600, "vencimento": "2026-12-15"}"""
						.formatted(clienteAlvo))),
				// Conta nova a cada chamada: depois de cancelada, ela não volta.
				new Rota("cancelar conta a receber", "FINANCEIRO_EDITAR",
						t -> api.acionar(t, CONTAS_RECEBER + "/" + api.contaReceber(proprietario) + "/cancelar")),
				new Rota("excluir conta a receber", "FINANCEIRO_EXCLUIR",
						t -> api.excluir(t, CONTAS_RECEBER + "/" + api.contaReceber(proprietario))),
				new Rota("listar contas a pagar", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, CONTAS_PAGAR)),
				new Rota("buscar conta a pagar", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, contaPagar)),
				new Rota("registrar conta a pagar", "FINANCEIRO_CRIAR",
						t -> api.registrarContaPagar(t, "Fornecedor", "100", "2026-12-10")),
				new Rota("editar conta a pagar", "FINANCEIRO_EDITAR", t -> api.alterar(t, contaPagar, """
						{"fornecedor": "Outro", "descricao": "Editada", "valor": 350, "vencimento": "2026-12-15"}""")),
				new Rota("cancelar conta a pagar", "FINANCEIRO_EDITAR",
						t -> api.acionar(t, CONTAS_PAGAR + "/" + api.contaPagar(proprietario) + "/cancelar")),
				new Rota("excluir conta a pagar", "FINANCEIRO_EXCLUIR",
						t -> api.excluir(t, CONTAS_PAGAR + "/" + api.contaPagar(proprietario))),
				// Pagamentos (HU24): conta nova a cada chamada, para o saldo não acabar.
				new Rota("listar recebimentos", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, contaReceber + "/pagamentos")),
				new Rota("registrar recebimento", "FINANCEIRO_PAGAMENTO_REGISTRAR",
						t -> api.registrarPagamento(t, "contas-receber", api.contaReceber(proprietario), "100", HOJE)),
				new Rota("estornar recebimento", "FINANCEIRO_PAGAMENTO_REGISTRAR", t -> estornar(t, "contas-receber",
						api.contaReceber(proprietario))),
				new Rota("listar pagamentos", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, contaPagar + "/pagamentos")),
				new Rota("registrar pagamento", "FINANCEIRO_PAGAMENTO_REGISTRAR",
						t -> api.registrarPagamento(t, "contas-pagar", api.contaPagar(proprietario), "100", HOJE)),
				new Rota("estornar pagamento", "FINANCEIRO_PAGAMENTO_REGISTRAR", t -> estornar(t, "contas-pagar",
						api.contaPagar(proprietario))),
				// Receitas e despesas avulsas (HU25): lançamento novo a cada exclusão.
				new Rota("listar receitas", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, "/api/financeiro/receitas")),
				new Rota("buscar receita", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, receita)),
				new Rota("registrar receita", "FINANCEIRO_CRIAR",
						t -> api.registrarLancamento(t, "receitas", "50", HOJE)),
				new Rota("editar receita", "FINANCEIRO_EDITAR", t -> api.alterar(t, receita, lancamento("60"))),
				new Rota("excluir receita", "FINANCEIRO_EXCLUIR",
						t -> api.excluir(t, "/api/financeiro/receitas/" + api.lancamento(proprietario, "receitas"))),
				new Rota("listar despesas", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, "/api/financeiro/despesas")),
				new Rota("buscar despesa", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, despesa)),
				new Rota("registrar despesa", "FINANCEIRO_CRIAR",
						t -> api.registrarLancamento(t, "despesas", "50", HOJE)),
				new Rota("editar despesa", "FINANCEIRO_EDITAR", t -> api.alterar(t, despesa, lancamento("70"))),
				new Rota("excluir despesa", "FINANCEIRO_EXCLUIR",
						t -> api.excluir(t, "/api/financeiro/despesas/" + api.lancamento(proprietario, "despesas"))),
				// Categorias e centros de custo (HU31): um novo a cada exclusão.
				new Rota("listar categorias", "FINANCEIRO_VISUALIZAR",
						t -> api.obter(t, "/api/financeiro/categorias")),
				new Rota("buscar categoria", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, categoria)),
				new Rota("criar categoria", "FINANCEIRO_CRIAR",
						t -> api.criarCategoria(t, "Categoria " + UUID.randomUUID(), "DESPESA")),
				new Rota("renomear categoria", "FINANCEIRO_EDITAR",
						t -> api.alterar(t, categoria, "{\"nome\": \"" + UUID.randomUUID() + "\"}")),
				new Rota("excluir categoria", "FINANCEIRO_EXCLUIR",
						t -> api.excluir(t, "/api/financeiro/categorias/" + api.categoria(proprietario, "RECEITA"))),
				new Rota("listar centros de custo", "FINANCEIRO_VISUALIZAR",
						t -> api.obter(t, "/api/financeiro/centros-custo")),
				new Rota("buscar centro de custo", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, centroCusto)),
				new Rota("criar centro de custo", "FINANCEIRO_CRIAR",
						t -> api.criarCentroCusto(t, "Centro " + UUID.randomUUID())),
				new Rota("renomear centro de custo", "FINANCEIRO_EDITAR",
						t -> api.alterar(t, centroCusto, "{\"nome\": \"" + UUID.randomUUID() + "\"}")),
				new Rota("excluir centro de custo", "FINANCEIRO_EXCLUIR",
						t -> api.excluir(t, "/api/financeiro/centros-custo/" + api.centroCusto(proprietario))),
				new Rota("classificar conta a receber", "FINANCEIRO_EDITAR",
						t -> api.alterar(t, contaReceber + "/classificacao",
								"{\"categoriaId\": \"" + categoriaAlvo + "\"}")),
				new Rota("classificar conta a pagar", "FINANCEIRO_EDITAR",
						t -> api.alterar(t, contaPagar + "/classificacao",
								"{\"centroCustoId\": \"" + centroCustoAlvo + "\"}")),
				// Parcelamentos (HU31): um novo a cada exclusão.
				new Rota("parcelar conta a receber", "FINANCEIRO_CRIAR",
						t -> api.parcelarReceber(t, clienteAlvo, null, "200", 2, "2027-01-10")),
				new Rota("buscar parcelamento a receber", "FINANCEIRO_VISUALIZAR",
						t -> api.obter(t, PARCELAMENTOS_RECEBER + "/" + api.parcelamento(proprietario, "contas-receber"))),
				new Rota("excluir parcelamento a receber", "FINANCEIRO_EXCLUIR",
						t -> api.excluir(t, PARCELAMENTOS_RECEBER + "/" + api.parcelamento(proprietario, "contas-receber"))),
				new Rota("parcelar conta a pagar", "FINANCEIRO_CRIAR", t -> api.parcelarPagar(t, "200", 2, "2027-01-10")),
				new Rota("buscar parcelamento a pagar", "FINANCEIRO_VISUALIZAR",
						t -> api.obter(t, PARCELAMENTOS_PAGAR + "/" + api.parcelamento(proprietario, "contas-pagar"))),
				new Rota("excluir parcelamento a pagar", "FINANCEIRO_EXCLUIR",
						t -> api.excluir(t, PARCELAMENTOS_PAGAR + "/" + api.parcelamento(proprietario, "contas-pagar"))),
				// Contratos (HU31): editar antes de encerrar, reabrir e cancelar; um novo a cada exclusão.
				new Rota("listar contratos", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, CONTRATOS)),
				new Rota("buscar contrato", "FINANCEIRO_VISUALIZAR", t -> api.obter(t, contrato)),
				new Rota("registrar contrato", "FINANCEIRO_CRIAR",
						t -> api.registrarContrato(t, clienteAlvo, null, "1000", "2026-01-01", null)),
				new Rota("editar contrato", "FINANCEIRO_EDITAR", t -> api.alterar(t, contrato, """
						{"clienteId": "%s", "objeto": "Editado", "valor": 13000, "inicio": "2026-01-01"}"""
						.formatted(clienteAlvo))),
				new Rota("encerrar contrato", "FINANCEIRO_EDITAR", t -> api.acionar(t, contrato + "/encerrar")),
				new Rota("reabrir contrato", "FINANCEIRO_EDITAR", t -> api.acionar(t, contrato + "/reabrir")),
				new Rota("cancelar contrato", "FINANCEIRO_EDITAR", t -> api.acionar(t, contrato + "/cancelar")),
				new Rota("excluir contrato", "FINANCEIRO_EXCLUIR",
						t -> api.excluir(t, CONTRATOS + "/" + api.contrato(proprietario))),
				// Relatórios (HU32).
				new Rota("fluxo de caixa", "FINANCEIRO_VISUALIZAR",
						t -> api.obter(t, "/api/financeiro/relatorios/fluxo-de-caixa")),
				new Rota("relatório por categoria", "FINANCEIRO_VISUALIZAR",
						t -> api.obter(t, "/api/financeiro/relatorios/por-categoria?formato=csv")),
				new Rota("relatório por centro de custo", "FINANCEIRO_VISUALIZAR",
						t -> api.obter(t, "/api/financeiro/relatorios/por-centro-custo")),
				// Dashboard (HU26).
				new Rota("ver dashboard", "DASHBOARD_VISUALIZAR", t -> api.obter(t, "/api/painel"))));
		rotas.addAll(rotasDeDocumentos());
		rotas.addAll(rotasDePortabilidade());
		return rotas;
	}

	/**
	 * Documentos (HU33): as cinco rotas de cada dono, com a permissão de ver ou de editar o dono. A
	 * exclusão leva um documento novo, anexado pelo proprietário.
	 */
	private List<Rota> rotasDeDocumentos() {
		List<Rota> rotas = new ArrayList<>();
		documentos.forEach((dono, documento) -> {
			String recurso = dono.substring("/api/".length(), dono.lastIndexOf('/'));
			String[] regras = REGRAS_DOS_DOCUMENTOS.get(recurso);
			String caminho = dono + "/documentos/" + documento;
			rotas.add(new Rota("listar documentos de " + recurso, regras[0], t -> api.obter(t, dono + "/documentos")));
			rotas.add(new Rota("buscar documento de " + recurso, regras[0], t -> api.obter(t, caminho)));
			rotas.add(new Rota("baixar documento de " + recurso, regras[0], t -> api.obter(t, caminho + "/conteudo")));
			rotas.add(new Rota("anexar documento a " + recurso, regras[1],
					t -> api.anexar(t, dono, "anexo.pdf", ApoioApi.PDF, null)));
			rotas.add(new Rota("excluir documento de " + recurso, regras[1],
					t -> api.excluir(t, dono + "/documentos/" + api.documento(proprietario, dono))));
		});
		return rotas;
	}

	/**
	 * Backup e exportação (HU35), só do proprietário. Um pedido por vez no escritório: quem pede espera
	 * o pacote ficar pronto antes da rota seguinte; buscar e baixar usam um backup já gerado.
	 */
	private List<Rota> rotasDePortabilidade() {
		String solicitacoes = "/api/portabilidade/solicitacoes/";
		return List.of(
				new Rota("pedir backup", PROPRIETARIO, t -> esperarGeracao(api.solicitarBackup(t))),
				new Rota("pedir exportação", PROPRIETARIO,
						t -> esperarGeracao(api.solicitarExportacao(t, "[\"CLIENTES\"]", "CSV"))),
				new Rota("listar backups e exportações", PROPRIETARIO, t -> api.obter(t, "/api/portabilidade/solicitacoes")),
				new Rota("buscar backup ou exportação", PROPRIETARIO,
						t -> api.obter(t, solicitacoes + api.backupConcluido(proprietario))),
				new Rota("baixar backup ou exportação", PROPRIETARIO,
						t -> api.obter(t, solicitacoes + api.backupConcluido(proprietario) + "/arquivo")));
	}

	private MvcTestResult esperarGeracao(MvcTestResult resposta) {
		if (resposta.getResponse().getStatus() == HttpStatus.ACCEPTED.value()) {
			api.solicitacaoConcluida(proprietario, UUID.fromString(campo(resposta, "$.id")));
		}
		return resposta;
	}

	/** Caminho do recurso → as regras de ver e de editar os documentos dele (HU33). */
	private static final Map<String, String[]> REGRAS_DOS_DOCUMENTOS = Map.of(
			"clientes", new String[] { "CLIENTE_VISUALIZAR", "CLIENTE_EDITAR" },
			"processos", new String[] { "PROCESSO_VISUALIZAR", "PROCESSO_EDITAR" },
			"atividades", new String[] { "ATIVIDADE_VISUALIZAR", "ATIVIDADE_EDITAR" },
			"financeiro/contratos", new String[] { "FINANCEIRO_VISUALIZAR", "FINANCEIRO_EDITAR" });

	private static String lancamento(String valor) {
		return """
				{"descricao": "Editado", "valor": %s, "data": "%s"}""".formatted(valor, HOJE);
	}

	private static final String HOJE = java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo")).toString();

	/** Pagamento novo do proprietário na conta; depois, o estorno com o token. */
	private MvcTestResult estornar(String token, String contas, UUID contaId) {
		UUID pagamento = api.pagamento(proprietario, contas, contaId);
		return api.excluir(token, "/api/financeiro/" + contas + "/" + contaId + "/pagamentos/" + pagamento);
	}

	private static final String CONTAS_RECEBER = "/api/financeiro/contas-receber";

	private static final String CONTAS_PAGAR = "/api/financeiro/contas-pagar";

	private static final String PARCELAMENTOS_RECEBER = CONTAS_RECEBER + "/parcelamentos";

	private static final String PARCELAMENTOS_PAGAR = CONTAS_PAGAR + "/parcelamentos";

	private static final String CONTRATOS = "/api/financeiro/contratos";

	/**
	 * Atividade nova na fila de uma equipe nova, de que o usuário do token é membro; depois, assumi-la
	 * com o token (HU28).
	 */
	private MvcTestResult assumirDaFila(String token) {
		UUID atividade = api.atividade(proprietario);
		UUID equipe = api.equipe(proprietario, api.usuarioDoToken(token));
		assertThat(api.delegar(proprietario, atividade, null, equipe)).hasStatus(HttpStatus.OK);
		return api.assumir(token, atividade);
	}

	/** Atividade nova do proprietário levada pelas ações {@code antes}; depois, a ação com o token. */
	private MvcTestResult acaoDeStatus(String token, String acao, String... antes) {
		String atividade = "/api/atividades/" + api.atividade(proprietario);
		for (String passo : antes) {
			assertThat(api.acionar(proprietario, atividade + "/" + passo)).hasStatus(HttpStatus.OK);
		}
		return api.acionar(token, atividade + "/" + acao);
	}

	private String movimentacoes() {
		return "/api/processos/" + processoMovimentado + "/movimentacoes";
	}

	private String prazos() {
		return "/api/processos/" + processoMovimentado + "/prazos";
	}

	private String audiencias() {
		return "/api/processos/" + processoMovimentado + "/audiencias";
	}

	private UUID prazoNovo() {
		return api.prazo(proprietario, processoMovimentado, "2026-12-31");
	}

	/** Audiência já passada: pode ser realizada. */
	private UUID audienciaNova() {
		return api.audiencia(proprietario, processoMovimentado, "2025-06-10T14:00:00-03:00");
	}

	// -------------------------------------------------------------- critério 1

	@Test
	void usuarioComAPermissaoExecutaAAcao() {
		String visualizar = membro("USUARIO_VISUALIZAR");
		String criar = membro("USUARIO_CRIAR");
		String editar = membro("USUARIO_EDITAR");
		String trocarGrupo = membro("USUARIO_GRUPO_TROCAR");
		String desativar = membro("USUARIO_DESATIVAR");
		// Quem configura só dá ou tira o que tem: com o catálogo inteiro, alcança as rotas de teste.
		String configurar = membro(Arrays.stream(Permissao.values()).map(Permissao::name).toArray(String[]::new));

		for (Rota rota : rotas()) {
			String token = switch (rota.regra()) {
				case "USUARIO_VISUALIZAR" -> visualizar;
				case "USUARIO_CRIAR" -> criar;
				case "USUARIO_EDITAR" -> editar;
				case "USUARIO_GRUPO_TROCAR" -> trocarGrupo;
				case "USUARIO_DESATIVAR" -> desativar;
				case CONFIGURAR -> configurar;
				default -> proprietario;
			};
			assertThat(rota.com(token).getResponse().getStatus()).as(rota.descricao()).isBetween(200, 299);
		}
	}

	// -------------------------------------------------------------- critério 2

	@Test
	void usuarioSemAPermissaoRecebe403EmTodaRotaProtegida() {
		String semPermissoes = membro();

		assertThat(rotas()).allSatisfy(rota -> {
			MvcTestResult resposta = rota.com(semPermissoes);
			assertThat(resposta).as(rota.descricao()).hasStatus(HttpStatus.FORBIDDEN);
			assertThat(campo(resposta, "$.type")).isEqualTo("/problemas/sem-permissao");
		});
		// Só o que é do próprio usuário dispensa permissão.
		assertThat(api.perfil(semPermissoes)).hasStatus(HttpStatus.OK);
		assertThat(api.obter(semPermissoes, "/api/escritorio")).hasStatus(HttpStatus.OK);
		assertThat(api.obter(semPermissoes, "/api/notificacoes")).hasStatus(HttpStatus.OK);
		assertThat(api.obter(semPermissoes, "/api/notificacoes/contagem")).hasStatus(HttpStatus.OK);
		assertThat(api.acionar(semPermissoes, "/api/notificacoes/marcar-todas-como-lidas")).hasStatus(HttpStatus.OK);
		MvcTestResult renovacao = api.renovar(semPermissoes);
		assertThat(renovacao).hasStatus(HttpStatus.OK);
		assertThat(api.sair(campo(renovacao, "$.token"))).hasStatus(HttpStatus.NO_CONTENT);
	}

	@Test
	void cadaPermissaoLiberaSoAsRotasDela() {
		String visualizar = membro("USUARIO_VISUALIZAR");

		assertThat(api.obter(visualizar, "/api/usuarios")).hasStatus(HttpStatus.OK);
		assertThat(rotas().stream().filter(rota -> !rota.regra().equals("USUARIO_VISUALIZAR")))
				.allSatisfy(rota -> assertThat(rota.com(visualizar)).as(rota.descricao())
						.hasStatus(HttpStatus.FORBIDDEN));
	}

	@Test
	void semPermissaoORecursoDeOutroEscritorioTambemResponde403() {
		String semPermissoes = membro();
		String outro = api.token(api.cadastrarEscritorio().email());
		UUID usuarioDoOutro = api.membro(outro, emailUnico(), "Advogado");

		// A resposta é a mesma para recurso do outro escritório e inexistente: não revela nada.
		assertThat(api.obter(semPermissoes, "/api/usuarios/" + usuarioDoOutro)).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(api.obter(semPermissoes, "/api/usuarios/" + UUID.randomUUID())).hasStatus(HttpStatus.FORBIDDEN);
	}

	// -------------------------------------------------------------- critério 3

	@Test
	void recursoDeOutroEscritorioResponde404MesmoComAPermissao() {
		Cadastro outroEscritorio = api.cadastrarEscritorio();
		String outro = api.token(outroEscritorio.email());
		UUID usuarioDoOutro = api.membro(outro, emailUnico(), "Advogado");
		String usuario = "/api/usuarios/" + usuarioDoOutro;
		String grupo = "/api/grupos/" + api.grupoPersonalizado(outro, "Recepção");
		String cliente = "/api/clientes/" + api.cliente(outro);
		UUID processoDoOutro = api.processo(outro);
		String processo = "/api/processos/" + processoDoOutro;
		UUID parteDoOutro = api.parte(outro, processoDoOutro);
		UUID movimentacaoDoOutro = api.movimentacao(outro, processoDoOutro);
		String movimentacaoAlheia = processo + "/movimentacoes/" + movimentacaoDoOutro;
		String atividade = "/api/atividades/" + api.atividade(outro);
		String equipe = "/api/equipes/" + api.equipe(outro, usuarioDoOutro);
		String honorario = "/api/financeiro/honorarios/" + api.honorario(outro);
		String contaReceber = CONTAS_RECEBER + "/" + api.contaReceber(outro);
		String contaPagar = CONTAS_PAGAR + "/" + api.contaPagar(outro);
		String receita = "/api/financeiro/receitas/" + api.lancamento(outro, "receitas");
		String despesa = "/api/financeiro/despesas/" + api.lancamento(outro, "despesas");
		String categoria = "/api/financeiro/categorias/" + api.categoria(outro, "RECEITA");
		String centroCusto = "/api/financeiro/centros-custo/" + api.centroCusto(outro);
		String parcelamentoReceber = PARCELAMENTOS_RECEBER + "/" + api.parcelamento(outro, "contas-receber");
		String parcelamentoPagar = PARCELAMENTOS_PAGAR + "/" + api.parcelamento(outro, "contas-pagar");
		String contrato = CONTRATOS + "/" + api.contrato(outro);
		UUID clienteProprio = api.cliente(proprietario);

		List<MvcTestResult> respostas = List.of(
				api.obter(proprietario, cliente),
				api.obter(proprietario, cliente + "/processos"),
				api.alterar(proprietario, cliente, """
						{"tipo": "PF", "nome": "Invadido", "documento": "%s", "telefones": ["71999990000"]}""".formatted(cpf())),
				api.acionar(proprietario, cliente + "/desativar"),
				api.acionar(proprietario, cliente + "/reativar"),
				api.excluir(proprietario, cliente),
				api.obter(proprietario, processo),
				api.alterar(proprietario, processo, """
						{"numeroCnj": "%s"}""".formatted(numeroCnj())),
				api.acionar(proprietario, processo + "/suspender"),
				api.acionar(proprietario, processo + "/desativar"),
				api.acionar(proprietario, processo + "/reativar"),
				api.obter(proprietario, processo + "/envolvidos"),
				api.alterar(proprietario, processo + "/clientes", "{\"clienteIds\": []}"),
				api.alterar(proprietario, processo + "/advogados", "{\"advogadoIds\": []}"),
				api.obter(proprietario, processo + "/partes"),
				api.postar(proprietario, processo + "/partes", """
						{"nome": "Invasora", "tipoPessoa": "PF", "polo": "ATIVO"}"""),
				api.alterar(proprietario, processo + "/partes/" + parteDoOutro, """
						{"nome": "Invadida", "tipoPessoa": "PF", "polo": "ATIVO"}"""),
				api.excluir(proprietario, processo + "/partes/" + parteDoOutro),
				api.obter(proprietario, processo + "/movimentacoes"),
				api.obter(proprietario, movimentacaoAlheia),
				api.registrarMovimentacao(proprietario, processoDoOutro, "2025-02-01", "Invasora"),
				api.alterar(proprietario, movimentacaoAlheia, """
						{"data": "2025-02-01", "descricao": "Invadida"}"""),
				api.excluir(proprietario, movimentacaoAlheia),
				api.obter(proprietario, atividade),
				api.alterar(proprietario, atividade, "{\"titulo\": \"Invadida\"}"),
				api.postar(proprietario, atividade + "/delegar", "{\"responsavelId\": \"" + usuarioDoOutro + "\"}"),
				api.acionar(proprietario, atividade + "/assumir"),
				api.obter(proprietario, atividade + "/comentarios"),
				api.postar(proprietario, atividade + "/comentarios", "{\"texto\": \"Invasor\"}"),
				api.obter(proprietario, atividade + "/historico"),
				api.obter(proprietario, equipe),
				api.alterar(proprietario, equipe, "{\"nome\": \"Invadida\"}"),
				api.alterar(proprietario, equipe + "/membros", "{\"membroIds\": []}"),
				api.excluir(proprietario, equipe),
				api.acionar(proprietario, atividade + "/iniciar"),
				api.acionar(proprietario, atividade + "/cancelar"),
				api.excluir(proprietario, atividade),
				api.obter(proprietario, honorario),
				api.alterar(proprietario, honorario, """
						{"clienteId": "%s", "processoId": "%s", "tipo": "FIXO", "valor": 1, "descricao": "Invadido"}"""
						.formatted(clienteProprio, api.processoCom(proprietario, clienteProprio))),
				api.excluir(proprietario, honorario),
				api.obter(proprietario, contaReceber),
				api.alterar(proprietario, contaReceber, """
						{"clienteId": "%s", "descricao": "Invadida", "valor": 1, "vencimento": "2026-12-10"}"""
						.formatted(clienteProprio)),
				api.acionar(proprietario, contaReceber + "/cancelar"),
				api.excluir(proprietario, contaReceber),
				api.obter(proprietario, contaPagar),
				api.alterar(proprietario, contaPagar, """
						{"fornecedor": "Invasor", "descricao": "Invadida", "valor": 1, "vencimento": "2026-12-10"}"""),
				api.acionar(proprietario, contaPagar + "/cancelar"),
				api.excluir(proprietario, contaPagar),
				api.obter(proprietario, contaReceber + "/pagamentos"),
				api.registrarPagamento(proprietario, "contas-pagar", UUID.fromString(
						contaPagar.substring(contaPagar.lastIndexOf('/') + 1)), "1", "2026-11-01"),
				api.excluir(proprietario, contaPagar + "/pagamentos/" + UUID.randomUUID()),
				api.obter(proprietario, receita),
				api.alterar(proprietario, receita, lancamento("1")),
				api.excluir(proprietario, receita),
				api.obter(proprietario, despesa),
				api.alterar(proprietario, despesa, lancamento("1")),
				api.excluir(proprietario, despesa),
				api.obter(proprietario, categoria),
				api.alterar(proprietario, categoria, "{\"nome\": \"Invadida\"}"),
				api.excluir(proprietario, categoria),
				api.obter(proprietario, centroCusto),
				api.alterar(proprietario, centroCusto, "{\"nome\": \"Invadido\"}"),
				api.excluir(proprietario, centroCusto),
				api.alterar(proprietario, contaReceber + "/classificacao", "{}"),
				api.alterar(proprietario, contaPagar + "/classificacao", "{}"),
				api.obter(proprietario, parcelamentoReceber),
				api.excluir(proprietario, parcelamentoReceber),
				api.obter(proprietario, parcelamentoPagar),
				api.excluir(proprietario, parcelamentoPagar),
				api.obter(proprietario, contrato),
				api.alterar(proprietario, contrato, """
						{"clienteId": "%s", "objeto": "Invadido", "valor": 1, "inicio": "2026-01-01"}"""
						.formatted(clienteProprio)),
				api.acionar(proprietario, contrato + "/encerrar"),
				api.acionar(proprietario, contrato + "/cancelar"),
				api.acionar(proprietario, contrato + "/reabrir"),
				api.excluir(proprietario, contrato),
				api.excluir(proprietario, processo),
				api.obter(proprietario, usuario),
				api.alterar(proprietario, usuario, """
						{"nome": "Invadido", "email": "%s"}""".formatted(emailUnico())),
				api.trocarGrupo(proprietario, usuarioDoOutro, advogado),
				api.obter(proprietario, usuario + "/permissoes"),
				api.definirPermissoesIndividuais(proprietario, usuarioDoOutro, List.of(), List.of()),
				api.acionar(proprietario, usuario + "/desativar"),
				api.acionar(proprietario, usuario + "/reativar"),
				api.obter(proprietario, grupo),
				api.alterar(proprietario, grupo, "{\"nome\": \"Invadido\"}"),
				api.alterar(proprietario, grupo + "/permissoes", "{\"permissoes\": []}"),
				api.excluir(proprietario, grupo));

		assertThat(respostas).allSatisfy(resposta -> assertThat(resposta).hasStatus(HttpStatus.NOT_FOUND));
		assertThat(api.obter(outro, usuario)).hasStatus(HttpStatus.OK);
		assertThat(campo(api.obter(outro, grupo), "$.nome")).isEqualTo("Recepção");
		assertThat(campo(api.obter(outro, cliente), "$.nome")).isEqualTo("Cliente");
		assertThat(campo(api.obter(outro, processo), "$.status")).isEqualTo("ATIVO");
	}

	// -------------------------------------------------------------- critério 4

	@Test
	void todasAsPermissoesSemSerProprietarioNaoDaoAcessoAsOperacoesDoDono() {
		// Alterar o escritório e o backup continuam do dono; grupos e permissões são uma permissão.
		String[] catalogo = Arrays.stream(Permissao.values()).map(Permissao::name).toArray(String[]::new);
		String quaseDono = membro(catalogo);

		List<String> doPerfil = JsonPath.read(ApoioApi.corpo(api.perfil(quaseDono)), "$.permissoes");
		assertThat(doPerfil).containsExactlyInAnyOrder(catalogo);
		assertThat(rotas().stream().filter(rota -> rota.regra().equals(PROPRIETARIO)))
				.allSatisfy(rota -> assertThat(rota.com(quaseDono)).as(rota.descricao())
						.hasStatus(HttpStatus.FORBIDDEN));
	}

	@Test
	void proprietarioRecebeOCatalogoInteiro() {
		List<String> doPerfil = JsonPath.read(ApoioApi.corpo(api.perfil(proprietario)), "$.permissoes");

		assertThat(doPerfil).containsExactlyInAnyOrder(
				Arrays.stream(Permissao.values()).map(Permissao::name).toArray(String[]::new));
	}

	// ------------------------------------------------------------- operacional

	@Test
	void endpointsOperacionaisDoActuatorSaoNegadosAQualquerUsuario() {
		assertThat(api.obter(proprietario, "/actuator/modulith")).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(api.obter(proprietario, "/actuator/info")).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(mvc.get().uri("/actuator/info").exchange()).hasStatus(HttpStatus.UNAUTHORIZED);
		assertThat(mvc.get().uri("/actuator/health").exchange()).hasStatus(HttpStatus.OK);
	}

	// ------------------------------------------------------------------ apoio

	/** Token de um membro novo, num grupo personalizado só com as permissões informadas. */
	private String membro(String... permissoes) {
		String nome = "Grupo " + UUID.randomUUID().toString().substring(0, 8);
		api.grupoPersonalizado(proprietario, nome, permissoes);
		String email = emailUnico();
		api.membro(proprietario, email, nome);
		return api.token(email);
	}

}
