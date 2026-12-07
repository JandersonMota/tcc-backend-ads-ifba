package br.com.juridora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * Chamadas de API repetidas nos testes de integração: cadastro de escritório (HU05),
 * login (HU06), logout (HU07), gestão de usuários (HU08), grupos (HU09), troca de grupo
 * (HU10), auditoria (HU12), clientes (HU13), processos (HU14), envolvidos do processo (HU15) e
 * leitura do corpo da resposta.
 */
public final class ApoioApi {

	public static final String SENHA = "senha-forte-123";

	private final MockMvcTester mvc;

	public ApoioApi(MockMvcTester mvc) {
		this.mvc = mvc;
	}

	/** Escritório cadastrado e o seu Proprietário. */
	public record Cadastro(UUID escritorioId, UUID usuarioId, String email) {
	}

	public Cadastro cadastrarEscritorio() {
		String email = emailUnico();
		MvcTestResult resposta = postar("/api/autenticacao/cadastro", """
				{"nomeEscritorio": "Escritório %s", "nome": "Proprietário", "email": "%s", "senha": "%s"}"""
				.formatted(email, email, SENHA));
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return new Cadastro(UUID.fromString(campo(resposta, "$.escritorioId")),
				UUID.fromString(campo(resposta, "$.usuarioId")), email);
	}

	public MvcTestResult login(String email, String senha) {
		return postar("/api/autenticacao/login", """
				{"email": "%s", "senha": "%s"}""".formatted(email, senha));
	}

	/** Token de um login que precisa dar certo. */
	public String token(String email) {
		MvcTestResult resposta = login(email, SENHA);
		assertThat(resposta).hasStatus(HttpStatus.OK);
		return campo(resposta, "$.token");
	}

	public MvcTestResult perfil(String token) {
		return mvc.get().uri("/api/perfil").header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange();
	}

	public MvcTestResult sair(String token) {
		return mvc.post().uri("/api/autenticacao/sair").header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange();
	}

	public MvcTestResult renovar(String token) {
		return mvc.post().uri("/api/autenticacao/renovar").header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange();
	}

	public MvcTestResult postar(String uri, String json) {
		return mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

	// ------------------------------------------------------- com token (HU08)

	public MvcTestResult obter(String token, String uri) {
		return mvc.get().uri(uri).header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange();
	}

	public MvcTestResult postar(String token, String uri, String json) {
		return mvc.post().uri(uri).header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

	/** POST sem corpo, para ações como {@code /desativar}. */
	public MvcTestResult acionar(String token, String uri) {
		return mvc.post().uri(uri).header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange();
	}

	public MvcTestResult alterar(String token, String uri, String json) {
		return mvc.put().uri(uri).header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

	public MvcTestResult excluir(String token, String uri) {
		return mvc.delete().uri(uri).header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange();
	}

	// ------------------------------------------------------------------ grupos (HU09)

	public MvcTestResult criarGrupo(String token, String nome, String... permissoes) {
		String lista = permissoes.length == 0 ? "" : "\"" + String.join("\", \"", permissoes) + "\"";
		return postar(token, "/api/grupos", """
				{"nome": "%s", "permissoes": [%s]}""".formatted(nome, lista));
	}

	/** Grupo personalizado criado pelo proprietário que precisa dar certo; devolve o ID. */
	public UUID grupoPersonalizado(String tokenProprietario, String nome, String... permissoes) {
		MvcTestResult resposta = criarGrupo(tokenProprietario, nome, permissoes);
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	/** ID de um grupo padrão do escritório do token, pelo nome (ex.: "Advogado"). */
	public UUID grupo(String token, String nome) {
		MvcTestResult resposta = obter(token, "/api/grupos");
		assertThat(resposta).hasStatus(HttpStatus.OK);
		List<String> ids = JsonPath.read(corpo(resposta), "$[?(@.nome == '" + nome + "')].id");
		assertThat(ids).hasSize(1);
		return UUID.fromString(ids.getFirst());
	}

	public MvcTestResult cadastrarUsuario(String token, String email, UUID grupoId) {
		return postar(token, "/api/usuarios", """
				{"nome": "Membro", "email": "%s", "senha": "%s", "grupoId": "%s"}""".formatted(email, SENHA, grupoId));
	}

	/** Usuário cadastrado no grupo informado que precisa dar certo; devolve o ID. */
	public UUID membro(String tokenProprietario, String email, String nomeGrupo) {
		MvcTestResult resposta = cadastrarUsuario(tokenProprietario, email, grupo(tokenProprietario, nomeGrupo));
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	// ------------------------------------------------------------ troca de grupo (HU10)

	public MvcTestResult trocarGrupo(String token, UUID usuarioId, UUID grupoId) {
		return alterar(token, "/api/usuarios/" + usuarioId + "/grupo", """
				{"grupoId": "%s"}""".formatted(grupoId));
	}

	// ------------------------------------------------------------------- clientes (HU13)

	/** {@code POST /api/clientes} de pessoa física com o nome e o CPF informados. */
	public MvcTestResult cadastrarCliente(String token, String nome, String cpf) {
		return postar(token, "/api/clientes", """
				{"tipo": "PF", "nome": "%s", "documento": "%s", "telefones": ["71999990000"]}""".formatted(nome, cpf));
	}

	/** Cliente PF com CPF novo que precisa dar certo; devolve o ID. */
	public UUID cliente(String token) {
		MvcTestResult resposta = cadastrarCliente(token, "Cliente", cpf());
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	/** CPF válido e aleatório, só com os dígitos. */
	public static String cpf() {
		int[] digitos = new int[11];
		do {
			for (int i = 0; i < 9; i++) {
				digitos[i] = java.util.concurrent.ThreadLocalRandom.current().nextInt(10);
			}
		}
		while (java.util.Arrays.stream(digitos, 0, 9).distinct().count() == 1);
		for (int tamanho = 9; tamanho <= 10; tamanho++) {
			int soma = 0;
			for (int i = 0; i < tamanho; i++) {
				soma += digitos[i] * (tamanho + 1 - i);
			}
			int resto = soma % 11;
			digitos[tamanho] = resto < 2 ? 0 : 11 - resto;
		}
		StringBuilder cpf = new StringBuilder();
		for (int digito : digitos) {
			cpf.append(digito);
		}
		return cpf.toString();
	}

	// ------------------------------------------------------------------ processos (HU14)

	/** {@code POST /api/processos} só com o número CNJ informado. */
	public MvcTestResult cadastrarProcesso(String token, String numeroCnj) {
		return postar(token, "/api/processos", """
				{"numeroCnj": "%s"}""".formatted(numeroCnj));
	}

	/** Processo com número novo que precisa dar certo; devolve o ID. */
	public UUID processo(String token) {
		MvcTestResult resposta = cadastrarProcesso(token, numeroCnj());
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	/** Número CNJ válido e aleatório do TJBA (J.TR = 8.05), ajuizado em 2025, formatado. */
	public static String numeroCnj() {
		return numeroCnj("8", "05");
	}

	/** Número CNJ válido e aleatório no segmento e tribunal informados, ajuizado em 2025, formatado. */
	public static String numeroCnj(String segmento, String tribunal) {
		java.util.concurrent.ThreadLocalRandom aleatorio = java.util.concurrent.ThreadLocalRandom.current();
		String sequencial = "%07d".formatted(aleatorio.nextInt(10_000_000));
		String origem = "%04d".formatted(aleatorio.nextInt(1, 10_000));
		String semDigito = sequencial + "2025" + segmento + tribunal + origem + "00";
		int resto = new java.math.BigInteger(semDigito).mod(java.math.BigInteger.valueOf(97)).intValue();
		return "%s-%02d.2025.%s.%s.%s".formatted(sequencial, 98 - resto, segmento, tribunal, origem);
	}

	// ------------------------------------------------------- envolvidos do processo (HU15)

	/** {@code PUT /api/processos/{id}/clientes} com o conjunto informado. */
	public MvcTestResult definirClientes(String token, UUID processoId, UUID... clienteIds) {
		return alterar(token, "/api/processos/" + processoId + "/clientes", """
				{"clienteIds": [%s]}""".formatted(lista(clienteIds)));
	}

	/** {@code PUT /api/processos/{id}/advogados} com o conjunto informado. */
	public MvcTestResult definirAdvogados(String token, UUID processoId, UUID... usuarioIds) {
		return alterar(token, "/api/processos/" + processoId + "/advogados", """
				{"advogadoIds": [%s]}""".formatted(lista(usuarioIds)));
	}

	/** {@code POST /api/processos/{id}/partes} de pessoa física sem documento. */
	public MvcTestResult adicionarParte(String token, UUID processoId, String nome, String polo) {
		return postar(token, "/api/processos/" + processoId + "/partes", """
				{"nome": "%s", "tipoPessoa": "PF", "polo": "%s"}""".formatted(nome, polo));
	}

	/** Parte que precisa dar certo; devolve o ID. */
	public UUID parte(String token, UUID processoId) {
		MvcTestResult resposta = adicionarParte(token, processoId, "Parte", "PASSIVO");
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	// ------------------------------------------------- movimentações do processo (HU16)

	/** {@code POST /api/processos/{id}/movimentacoes}; data ISO ({@code 2026-08-20}). */
	public MvcTestResult registrarMovimentacao(String token, UUID processoId, String data, String descricao) {
		return postar(token, "/api/processos/" + processoId + "/movimentacoes", """
				{"data": "%s", "descricao": "%s"}""".formatted(data, descricao));
	}

	/** Movimentação de 01/01/2025 (processos de teste são de 2025) que precisa dar certo; devolve o ID. */
	public UUID movimentacao(String token, UUID processoId) {
		MvcTestResult resposta = registrarMovimentacao(token, processoId, "2025-01-01", "Movimentação");
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	// ------------------------------------------- prazos e audiências do processo (HU27)

	/** {@code POST /api/processos/{id}/prazos} com descrição e data final ISO; quem agenda é o responsável. */
	public MvcTestResult registrarPrazo(String token, UUID processoId, String descricao, String dataFim) {
		return postar(token, "/api/processos/" + processoId + "/prazos", """
				{"descricao": "%s", "dataFim": "%s"}""".formatted(descricao, dataFim));
	}

	/** Prazo que precisa dar certo; devolve o ID. */
	public UUID prazo(String token, UUID processoId, String dataFim) {
		MvcTestResult resposta = registrarPrazo(token, processoId, "Prazo", dataFim);
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	/** {@code POST /api/processos/{id}/audiencias} de conciliação; data e hora ISO com fuso. */
	public MvcTestResult agendarAudiencia(String token, UUID processoId, String dataHora) {
		return postar(token, "/api/processos/" + processoId + "/audiencias", """
				{"tipo": "CONCILIACAO", "dataHora": "%s", "local": "Sala 3"}""".formatted(dataHora));
	}

	/** Audiência que precisa dar certo; devolve o ID. */
	public UUID audiencia(String token, UUID processoId, String dataHora) {
		MvcTestResult resposta = agendarAudiencia(token, processoId, dataHora);
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	// -------------------------------------------------------------- atividades (HU18)

	/** {@code POST /api/atividades} só com título e, se informados, cliente e processo. */
	public MvcTestResult criarAtividade(String token, String titulo, UUID clienteId, UUID processoId) {
		return postar(token, "/api/atividades", """
				{"titulo": "%s", "clienteId": %s, "processoId": %s}""".formatted(titulo, json(clienteId),
				json(processoId)));
	}

	/** Atividade sem vínculo que precisa dar certo; devolve o ID. */
	public UUID atividade(String token) {
		MvcTestResult resposta = criarAtividade(token, "Atividade", null, null);
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	/** {@code POST /api/atividades/{id}/delegar} (HU19). */
	public MvcTestResult delegar(String token, UUID atividadeId, UUID responsavelId) {
		return postar(token, "/api/atividades/" + atividadeId + "/delegar", """
				{"responsavelId": %s}""".formatted(json(responsavelId)));
	}

	// ----------------------------------------------------------------- equipes (HU28)

	/** {@code POST /api/equipes} com os membros informados. */
	public MvcTestResult criarEquipe(String token, String nome, UUID... membros) {
		return postar(token, "/api/equipes", """
				{"nome": "%s", "membroIds": [%s]}""".formatted(nome, lista(membros)));
	}

	/** Equipe de nome único com os membros, que precisa dar certo; devolve o ID. */
	public UUID equipe(String token, UUID... membros) {
		MvcTestResult resposta = criarEquipe(token, "Equipe " + UUID.randomUUID(), membros);
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	/** {@code POST /api/atividades/{id}/delegar} com responsável e equipe (HU28); {@code null} omite. */
	public MvcTestResult delegar(String token, UUID atividadeId, UUID responsavelId, UUID equipeId) {
		return postar(token, "/api/atividades/" + atividadeId + "/delegar", """
				{"responsavelId": %s, "equipeId": %s}""".formatted(json(responsavelId), json(equipeId)));
	}

	/** {@code POST /api/atividades/{id}/assumir} (HU28). */
	public MvcTestResult assumir(String token, UUID atividadeId) {
		return acionar(token, "/api/atividades/" + atividadeId + "/assumir");
	}

	// ------------------------------------------------- permissões individuais (HU30)

	/** {@code PUT /api/usuarios/{id}/permissoes} com os códigos concedidos e revogados. */
	public MvcTestResult definirPermissoesIndividuais(String token, UUID usuarioId, List<String> concedidas,
			List<String> revogadas) {
		return alterar(token, "/api/usuarios/" + usuarioId + "/permissoes", """
				{"concedidas": %s, "revogadas": %s}""".formatted(codigos(concedidas), codigos(revogadas)));
	}

	private static String codigos(List<String> codigos) {
		return codigos.stream().map(codigo -> "\"" + codigo + "\"")
				.collect(java.util.stream.Collectors.joining(", ", "[", "]"));
	}

	// ------------------------------------------------------------- comentários (HU29)

	/** {@code POST /api/atividades/{id}/comentarios}. */
	public MvcTestResult comentar(String token, UUID atividadeId, String texto) {
		return postar(token, "/api/atividades/" + atividadeId + "/comentarios", """
				{"texto": "%s"}""".formatted(texto));
	}

	/** Comentário que precisa dar certo; devolve o ID. */
	public UUID comentario(String token, UUID atividadeId) {
		MvcTestResult resposta = comentar(token, atividadeId, "Comentário");
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	/** ID do usuário do token, pelo perfil. */
	public UUID usuarioDoToken(String token) {
		return UUID.fromString(campo(perfil(token), "$.id"));
	}

	// -------------------------------------------------------------- honorários (HU22)

	/** {@code POST /api/financeiro/honorarios} de um honorário fixo com o valor informado. */
	public MvcTestResult registrarHonorario(String token, UUID clienteId, UUID processoId, String valor) {
		return postar(token, "/api/financeiro/honorarios", """
				{"clienteId": %s, "processoId": %s, "tipo": "FIXO", "valor": %s, "descricao": "Honorário"}"""
				.formatted(json(clienteId), json(processoId), valor));
	}

	/** Processo novo com o cliente vinculado (HU15), pronto para receber honorários. */
	public UUID processoCom(String token, UUID clienteId) {
		UUID processo = processo(token);
		assertThat(definirClientes(token, processo, clienteId)).hasStatus(HttpStatus.OK);
		return processo;
	}

	/** Honorário de um cliente novo em um processo novo, que precisa dar certo; devolve o ID. */
	public UUID honorario(String token) {
		UUID cliente = cliente(token);
		MvcTestResult resposta = registrarHonorario(token, cliente, processoCom(token, cliente), "1500.00");
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	// --------------------------------------------------------------- contratos (HU31)

	/** {@code POST /api/financeiro/contratos} com o valor e a vigência informados ({@code fim} pode ser nulo). */
	public MvcTestResult registrarContrato(String token, UUID clienteId, UUID processoId, String valor, String inicio,
			String fim) {
		return postar(token, "/api/financeiro/contratos", """
				{"clienteId": %s, "processoId": %s, "objeto": "Prestação de serviços", "valor": %s,
				 "inicio": "%s", "fim": %s}"""
				.formatted(json(clienteId), json(processoId), valor, inicio, fim == null ? "null" : "\"" + fim + "\""));
	}

	/** Contrato vigente de um cliente novo, sem processo, que precisa dar certo; devolve o ID. */
	public UUID contrato(String token) {
		MvcTestResult resposta = registrarContrato(token, cliente(token), null, "12000", "2026-01-01", null);
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	/** {@code POST /api/financeiro/honorarios} ligado ao contrato informado. */
	public MvcTestResult registrarHonorarioNoContrato(String token, UUID clienteId, UUID processoId, String valor,
			UUID contratoId) {
		return postar(token, "/api/financeiro/honorarios", """
				{"clienteId": %s, "processoId": %s, "tipo": "FIXO", "valor": %s, "descricao": "Honorário",
				 "contratoId": %s}"""
				.formatted(json(clienteId), json(processoId), valor, json(contratoId)));
	}

	// ------------------------------------------------------------------ contas (HU23)

	/** {@code POST /api/financeiro/contas-receber} com o valor e o vencimento informados. */
	public MvcTestResult registrarContaReceber(String token, UUID clienteId, UUID honorarioId, String valor,
			String vencimento) {
		return postar(token, "/api/financeiro/contas-receber", """
				{"clienteId": %s, "honorarioId": %s, "descricao": "Parcela", "valor": %s, "vencimento": "%s"}"""
				.formatted(json(clienteId), json(honorarioId), valor, vencimento));
	}

	/** Conta a receber avulsa de um cliente novo, que precisa dar certo; devolve o ID. */
	public UUID contaReceber(String token) {
		MvcTestResult resposta = registrarContaReceber(token, cliente(token), null, "500.00", "2026-12-10");
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	/** {@code POST /api/financeiro/contas-pagar} com o valor e o vencimento informados. */
	public MvcTestResult registrarContaPagar(String token, String fornecedor, String valor, String vencimento) {
		return postar(token, "/api/financeiro/contas-pagar", """
				{"fornecedor": "%s", "descricao": "Despesa", "valor": %s, "vencimento": "%s"}"""
				.formatted(fornecedor, valor, vencimento));
	}

	/** Conta a pagar que precisa dar certo; devolve o ID. */
	public UUID contaPagar(String token) {
		MvcTestResult resposta = registrarContaPagar(token, "Fornecedor", "300.00", "2026-12-10");
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	// ---------------------------------------------------------- parcelamentos (HU31)

	/** {@code POST /api/financeiro/contas-receber/parcelamentos}. */
	public MvcTestResult parcelarReceber(String token, UUID clienteId, UUID honorarioId, String valorTotal,
			int parcelas, String primeiroVencimento) {
		return postar(token, "/api/financeiro/contas-receber/parcelamentos", """
				{"clienteId": %s, "honorarioId": %s, "descricao": "Honorários", "valorTotal": %s, "parcelas": %d,
				 "primeiroVencimento": "%s"}"""
				.formatted(json(clienteId), json(honorarioId), valorTotal, parcelas, primeiroVencimento));
	}

	/** {@code POST /api/financeiro/contas-pagar/parcelamentos}. */
	public MvcTestResult parcelarPagar(String token, String valorTotal, int parcelas, String primeiroVencimento) {
		return postar(token, "/api/financeiro/contas-pagar/parcelamentos", """
				{"fornecedor": "Fornecedor", "descricao": "Compra", "valorTotal": %s, "parcelas": %d,
				 "primeiroVencimento": "%s"}""".formatted(valorTotal, parcelas, primeiroVencimento));
	}

	/**
	 * Parcelamento em 2 de R$ 200, que precisa dar certo; devolve o ID.
	 *
	 * @param contas {@code contas-receber} (de um cliente novo) ou {@code contas-pagar}
	 */
	public UUID parcelamento(String token, String contas) {
		MvcTestResult resposta = "contas-receber".equals(contas)
				? parcelarReceber(token, cliente(token), null, "200", 2, "2027-01-10")
				: parcelarPagar(token, "200", 2, "2027-01-10");
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	// -------------------------------------------------------------- pagamentos (HU24)

	/**
	 * {@code POST /api/financeiro/{contas}/{id}/pagamentos} em PIX.
	 *
	 * @param contas {@code contas-receber} ou {@code contas-pagar}
	 */
	public MvcTestResult registrarPagamento(String token, String contas, UUID contaId, String valor, String data) {
		return postar(token, "/api/financeiro/" + contas + "/" + contaId + "/pagamentos", """
				{"data": "%s", "valor": %s, "forma": "PIX"}""".formatted(data, valor));
	}

	/** Pagamento de R$ 100 com a data de hoje que precisa dar certo; devolve o ID. */
	public UUID pagamento(String token, String contas, UUID contaId) {
		MvcTestResult resposta = registrarPagamento(token, contas, contaId, "100",
				java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo")).toString());
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	// ------------------------------------------------- receitas e despesas (HU25)

	/**
	 * {@code POST /api/financeiro/{lancamentos}} de um lançamento avulso.
	 *
	 * @param lancamentos {@code receitas} ou {@code despesas}
	 */
	public MvcTestResult registrarLancamento(String token, String lancamentos, String valor, String data) {
		return postar(token, "/api/financeiro/" + lancamentos, """
				{"descricao": "Avulso", "valor": %s, "data": "%s"}""".formatted(valor, data));
	}

	/** Lançamento avulso de R$ 50 com a data de hoje que precisa dar certo; devolve o ID. */
	public UUID lancamento(String token, String lancamentos) {
		MvcTestResult resposta = registrarLancamento(token, lancamentos, "50",
				java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo")).toString());
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	// ------------------------------------------ categorias e centros de custo (HU31)

	/** {@code POST /api/financeiro/categorias}; tipo {@code RECEITA} ou {@code DESPESA}. */
	public MvcTestResult criarCategoria(String token, String nome, String tipo) {
		return postar(token, "/api/financeiro/categorias", """
				{"nome": "%s", "tipo": "%s"}""".formatted(nome, tipo));
	}

	/** Categoria de nome único do tipo, que precisa dar certo; devolve o ID. */
	public UUID categoria(String token, String tipo) {
		MvcTestResult resposta = criarCategoria(token, "Categoria " + UUID.randomUUID(), tipo);
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	/** {@code POST /api/financeiro/centros-custo}. */
	public MvcTestResult criarCentroCusto(String token, String nome) {
		return postar(token, "/api/financeiro/centros-custo", """
				{"nome": "%s"}""".formatted(nome));
	}

	/** Centro de custo de nome único, que precisa dar certo; devolve o ID. */
	public UUID centroCusto(String token) {
		MvcTestResult resposta = criarCentroCusto(token, "Centro " + UUID.randomUUID());
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	private static String json(UUID id) {
		return id == null ? "null" : "\"" + id + "\"";
	}

	private static String lista(UUID... ids) {
		return java.util.Arrays.stream(ids).map(id -> "\"" + id + "\"")
				.collect(java.util.stream.Collectors.joining(", "));
	}

	// ------------------------------------------------------------------ auditoria (HU12)

	// ---------------------------------------------------------------- documentos (HU33)

	/** PDF mínimo válido (começa com a assinatura {@code %PDF-}). */
	public static final byte[] PDF = "%PDF-1.7\n1 0 obj << >> endobj\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

	/** {@code POST <dono>/documentos} em multipart, com o arquivo em {@code arquivo}. */
	public MvcTestResult anexar(String token, String dono, String nome, byte[] conteudo, String descricao) {
		var pedido = mvc.post().uri(dono + "/documentos").multipart()
				.file(new MockMultipartFile("arquivo", nome, "application/octet-stream", conteudo))
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
		if (descricao != null) {
			pedido.param("descricao", descricao);
		}
		return pedido.exchange();
	}

	/** Um PDF anexado ao dono ({@code /api/clientes/{id}}, por exemplo), que precisa dar certo. */
	public UUID documento(String token, String dono) {
		MvcTestResult resposta = anexar(token, dono, "peticao.pdf", PDF, null);
		assertThat(resposta).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(campo(resposta, "$.id"));
	}

	/** {@code GET /api/auditoria} com a query string informada (sem o {@code ?}; pode ser vazia). */
	public MvcTestResult auditoria(String token, String consulta) {
		return obter(token, "/api/auditoria" + (consulta.isEmpty() ? "" : "?" + consulta));
	}

	/**
	 * Registros de auditoria da consulta, esperando até haver ao menos {@code minimo}: a auditoria
	 * é gravada depois do commit, em outra thread.
	 */
	public List<Map<String, Object>> registrosDeAuditoria(String token, String consulta, int minimo) {
		AtomicReference<List<Map<String, Object>>> registros =
				new AtomicReference<>();
		await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
			MvcTestResult resposta = auditoria(token, consulta);
			assertThat(resposta).hasStatus(HttpStatus.OK);
			List<Map<String, Object>> conteudo = JsonPath.read(corpo(resposta), "$.content");
			assertThat(conteudo).hasSizeGreaterThanOrEqualTo(minimo);
			registros.set(conteudo);
		});
		return registros.get();
	}

	// ------------------------------------------------------------ notificações (HU34)

	/**
	 * Notificações do usuário do token, da mais recente para a mais antiga, esperando até haver ao
	 * menos {@code minimo}: são geradas depois do commit, em outra thread.
	 */
	public List<Map<String, Object>> notificacoes(String token, int minimo) {
		AtomicReference<List<Map<String, Object>>> notificacoes = new AtomicReference<>();
		await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
			MvcTestResult resposta = obter(token, "/api/notificacoes?size=100");
			assertThat(resposta).hasStatus(HttpStatus.OK);
			List<Map<String, Object>> conteudo = JsonPath.read(corpo(resposta), "$.content");
			assertThat(conteudo).hasSizeGreaterThanOrEqualTo(minimo);
			notificacoes.set(conteudo);
		});
		return notificacoes.get();
	}

	// ---------------------------------------------------- backup e exportação (HU35)

	public MvcTestResult solicitarBackup(String token) {
		return acionar(token, "/api/portabilidade/backups");
	}

	/** {@code conjuntos} em JSON, como {@code ["CLIENTES"]}. */
	public MvcTestResult solicitarExportacao(String token, String conjuntos, String formato) {
		return postar(token, "/api/portabilidade/exportacoes", """
				{"conjuntos": %s, "formato": "%s"}""".formatted(conjuntos, formato));
	}

	/**
	 * A solicitação depois de gerada, esperando até sair de {@code PENDENTE}/{@code EM_ANDAMENTO}: o
	 * pacote é gerado depois do commit, em outra thread. Falha se não concluir.
	 */
	public Map<String, Object> solicitacaoConcluida(String token, UUID id) {
		AtomicReference<Map<String, Object>> solicitacao = new AtomicReference<>();
		await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
			MvcTestResult resposta = obter(token, "/api/portabilidade/solicitacoes/" + id);
			assertThat(resposta).hasStatus(HttpStatus.OK);
			Map<String, Object> conteudo = JsonPath.read(corpo(resposta), "$");
			assertThat(conteudo.get("status")).isNotIn("PENDENTE", "EM_ANDAMENTO");
			solicitacao.set(conteudo);
		});
		assertThat(solicitacao.get()).containsEntry("status", "CONCLUIDA");
		return solicitacao.get();
	}

	/** Um backup pedido e já gerado; devolve o ID da solicitação. */
	public UUID backupConcluido(String token) {
		MvcTestResult resposta = solicitarBackup(token);
		assertThat(resposta).hasStatus(HttpStatus.ACCEPTED);
		UUID id = UUID.fromString(campo(resposta, "$.id"));
		solicitacaoConcluida(token, id);
		return id;
	}

	public static String campo(MvcTestResult resposta, String caminho) {
		Object valor = JsonPath.read(corpo(resposta), caminho);
		return String.valueOf(valor);
	}

	public static String corpo(MvcTestResult resposta) {
		try {
			return resposta.getResponse().getContentAsString(StandardCharsets.UTF_8);
		}
		catch (UnsupportedEncodingException excecao) {
			throw new IllegalStateException(excecao);
		}
	}

	public static String emailUnico() {
		return "pessoa-" + UUID.randomUUID() + "@exemplo.com";
	}

}
