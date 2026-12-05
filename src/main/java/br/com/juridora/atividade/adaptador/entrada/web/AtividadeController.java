package br.com.juridora.atividade.adaptador.entrada.web;

import java.net.URI;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.atividade.aplicacao.casodeuso.AlterarAtividadeCasoDeUso;
import br.com.juridora.atividade.aplicacao.casodeuso.AssumirAtividadeCasoDeUso;
import br.com.juridora.atividade.aplicacao.casodeuso.CriarAtividadeCasoDeUso;
import br.com.juridora.atividade.aplicacao.casodeuso.DelegarAtividadeCasoDeUso;
import br.com.juridora.atividade.aplicacao.casodeuso.ExcluirAtividadeCasoDeUso;
import br.com.juridora.atividade.aplicacao.casodeuso.MudarStatusDaAtividadeCasoDeUso;
import br.com.juridora.atividade.aplicacao.consulta.ConsultarAtividadesCasoDeUso;
import br.com.juridora.atividade.aplicacao.consulta.DadosDaAtividade;
import br.com.juridora.atividade.dominio.modelo.AcaoDeStatus;
import br.com.juridora.atividade.dominio.modelo.FiltroAtividades;
import br.com.juridora.atividade.dominio.modelo.Prioridade;
import br.com.juridora.atividade.dominio.modelo.StatusAtividade;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Atividades do escritório (HU18, RF18). Ler exige {@code ATIVIDADE_VISUALIZAR}; criar,
 * {@code ATIVIDADE_CRIAR}; editar, {@code ATIVIDADE_EDITAR}; excluir, {@code ATIVIDADE_EXCLUIR}; delegar,
 * {@code ATIVIDADE_DELEGAR} (HU19), inclusive a uma equipe (HU28); assumir a atividade da fila da equipe,
 * {@code ATIVIDADE_VISUALIZAR} e ser membro (HU28); mudar o status, o responsável ou quem tem
 * {@code ATIVIDADE_EDITAR} (HU20) (Matriz de Permissões). O escritório vem do token; atividade de
 * outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/atividades")
@Tag(name = "Atividades", description = "Atividades do escritório, ligadas ou não a cliente e processo")
class AtividadeController {

	/** Campos aceitos em {@code sort} → propriedade da entidade; os demais são ignorados. */
	private static final Map<String, String> ORDENACOES = Map.of("titulo", "titulo", "prazo", "prazo",
			"criadaEm", "createdAt");

	private final ConsultarAtividadesCasoDeUso consultar;

	private final CriarAtividadeCasoDeUso criar;

	private final AlterarAtividadeCasoDeUso alterar;

	private final ExcluirAtividadeCasoDeUso excluir;

	private final DelegarAtividadeCasoDeUso delegar;

	private final MudarStatusDaAtividadeCasoDeUso mudarStatus;

	private final AssumirAtividadeCasoDeUso assumir;

	private final TenantContext tenantContext;

	AtividadeController(ConsultarAtividadesCasoDeUso consultar, CriarAtividadeCasoDeUso criar,
			AlterarAtividadeCasoDeUso alterar, ExcluirAtividadeCasoDeUso excluir, DelegarAtividadeCasoDeUso delegar,
			MudarStatusDaAtividadeCasoDeUso mudarStatus, AssumirAtividadeCasoDeUso assumir,
			TenantContext tenantContext) {
		this.consultar = consultar;
		this.criar = criar;
		this.alterar = alterar;
		this.excluir = excluir;
		this.delegar = delegar;
		this.mudarStatus = mudarStatus;
		this.assumir = assumir;
		this.tenantContext = tenantContext;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('ATIVIDADE_VISUALIZAR')")
	@Operation(summary = "Lista as atividades",
			description = "Por padrão, só as pendentes (sem CONCLUIDA e CANCELADA), do prazo mais próximo para o mais "
					+ "distante (sem prazo no fim) e, no mesmo prazo, da prioridade ALTA para a BAIXA. "
					+ "responsavel=eu traz as atividades do usuário do token (\"minhas atividades\"); "
					+ "responsavel=<id> as de outro usuário; responsavel=nenhum as que estão na fila de uma equipe. "
					+ "equipe=<id> traz as atividades da equipe; equipe=minhas as das equipes de que o usuário "
					+ "é membro (com responsavel=nenhum, a fila das minhas equipes). status e prioridade aceitam "
					+ "vários valores. clienteId e processoId filtram pelo vínculo. sort aceita titulo, prazo e "
					+ "criadaEm.")
	PagedModel<AtividadeResponse> listar(@RequestParam(required = false) UUID clienteId,
			@RequestParam(required = false) UUID processoId,
			@RequestParam(required = false) String responsavel,
			@RequestParam(required = false) String equipe,
			@RequestParam(required = false) Set<StatusAtividade> status,
			@RequestParam(required = false) Set<Prioridade> prioridade,
			@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		boolean semResponsavel = ehValor(responsavel, NENHUM);
		boolean minhasEquipes = ehValor(equipe, MINHAS);
		FiltroAtividades filtro = new FiltroAtividades(clienteId, processoId,
				semResponsavel ? null : responsavel(responsavel), status, prioridade,
				minhasEquipes ? null : id(equipe, "equipe", "\"minhas\" ou o ID de uma equipe"),
				minhasEquipes ? tenantContext.usuarioAtual() : null, semResponsavel);
		return new PagedModel<>(consultar.listar(filtro, comOrdenacaoPermitida(pagina)).map(AtividadeResponse::de));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('ATIVIDADE_VISUALIZAR')")
	AtividadeResponse buscar(@PathVariable UUID id) {
		return AtividadeResponse.de(consultar.buscar(id));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('ATIVIDADE_CRIAR')")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Cria uma atividade",
			description = "Nasce A_FAZER, com quem criou como responsável. Cliente (ativo) e processo (não "
					+ "desativado) são opcionais e independentes.")
	ResponseEntity<AtividadeResponse> criar(@Valid @RequestBody AtividadeRequest request) {
		DadosDaAtividade nova = criar.criar(request.paraComando());
		return ResponseEntity.created(URI.create("/api/atividades/" + nova.id())).body(AtividadeResponse.de(nova));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('ATIVIDADE_EDITAR')")
	@Operation(summary = "Substitui os dados da atividade",
			description = "Cliente ou processo ausente desvincula. Status e responsável não mudam aqui.")
	AtividadeResponse alterar(@PathVariable UUID id, @Valid @RequestBody AtividadeRequest request) {
		return AtividadeResponse.de(alterar.alterar(id, request.paraComando()));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAuthority('ATIVIDADE_EXCLUIR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void excluir(@PathVariable UUID id) {
		excluir.excluir(id);
	}

	@PostMapping("/{id}/delegar")
	@PreAuthorize("hasAuthority('ATIVIDADE_DELEGAR')")
	@Operation(summary = "Delega a atividade a outro usuário, a uma equipe ou a um membro dela",
			description = "responsavelId: qualquer usuário ativo do escritório; a atividade sai da equipe. "
					+ "equipeId: a atividade vai para a fila da equipe, sem responsável, até um membro assumi-la "
					+ "(a equipe precisa de um membro ativo). Os dois: o responsável precisa ser membro da equipe. "
					+ "Atividade concluída ou cancelada não é delegada (422). Delegar ao que já está não muda nada.")
	AtividadeResponse delegar(@PathVariable UUID id, @Valid @RequestBody DelegarAtividadeRequest request) {
		return AtividadeResponse.de(delegar.delegar(id, request.responsavelId(), request.equipeId()));
	}

	@PostMapping("/{id}/assumir")
	@PreAuthorize("hasAuthority('ATIVIDADE_VISUALIZAR')")
	@Operation(summary = "Assume a atividade da fila da equipe",
			description = "Quem assume vira o responsável, e a atividade continua na equipe. Só membros da equipe "
					+ "(403 para os demais). Atividade fora de equipe ou que já tem responsável → 422.")
	AtividadeResponse assumir(@PathVariable UUID id) {
		return AtividadeResponse.de(assumir.assumir(id));
	}

	// ------------------------------------------------------- status (HU20, RN15)
	// Uma rota por ação do diagrama de estados. O responsável muda o status da própria atividade
	// mesmo sem ATIVIDADE_EDITAR; os demais precisam da permissão.

	private static final String RESPONSAVEL_OU_EDITAR =
			"hasAuthority('ATIVIDADE_EDITAR') or @responsavelDaAtividade.eh(#id)";

	@PostMapping("/{id}/iniciar")
	@PreAuthorize(RESPONSAVEL_OU_EDITAR)
	@Operation(summary = "A_FAZER → EM_ANDAMENTO")
	AtividadeResponse iniciar(@PathVariable UUID id) {
		return mudar(id, AcaoDeStatus.INICIAR);
	}

	@PostMapping("/{id}/concluir")
	@PreAuthorize(RESPONSAVEL_OU_EDITAR)
	@Operation(summary = "EM_ANDAMENTO → CONCLUIDA")
	AtividadeResponse concluir(@PathVariable UUID id) {
		return mudar(id, AcaoDeStatus.CONCLUIR);
	}

	@PostMapping("/{id}/reabrir")
	@PreAuthorize(RESPONSAVEL_OU_EDITAR)
	@Operation(summary = "CONCLUIDA → REFAZER")
	AtividadeResponse reabrir(@PathVariable UUID id) {
		return mudar(id, AcaoDeStatus.REABRIR);
	}

	@PostMapping("/{id}/retomar")
	@PreAuthorize(RESPONSAVEL_OU_EDITAR)
	@Operation(summary = "REFAZER → EM_ANDAMENTO")
	AtividadeResponse retomar(@PathVariable UUID id) {
		return mudar(id, AcaoDeStatus.RETOMAR);
	}

	@PostMapping("/{id}/bloquear")
	@PreAuthorize(RESPONSAVEL_OU_EDITAR)
	@Operation(summary = "A_FAZER, EM_ANDAMENTO ou REFAZER → BLOQUEADA", description = "Guarda o status atual.")
	AtividadeResponse bloquear(@PathVariable UUID id) {
		return mudar(id, AcaoDeStatus.BLOQUEAR);
	}

	@PostMapping("/{id}/desbloquear")
	@PreAuthorize(RESPONSAVEL_OU_EDITAR)
	@Operation(summary = "BLOQUEADA → status anterior ao bloqueio")
	AtividadeResponse desbloquear(@PathVariable UUID id) {
		return mudar(id, AcaoDeStatus.DESBLOQUEAR);
	}

	@PostMapping("/{id}/cancelar")
	@PreAuthorize(RESPONSAVEL_OU_EDITAR)
	@Operation(summary = "Qualquer status não final → CANCELADA", description = "Cancelada é final.")
	AtividadeResponse cancelar(@PathVariable UUID id) {
		return mudar(id, AcaoDeStatus.CANCELAR);
	}

	private AtividadeResponse mudar(UUID id, AcaoDeStatus acao) {
		return AtividadeResponse.de(mudarStatus.aplicar(id, acao));
	}

	private static Pageable comOrdenacaoPermitida(Pageable pagina) {
		Sort ordenacao = Sort.by(pagina.getSort().stream()
				.filter(ordem -> ORDENACOES.containsKey(ordem.getProperty()))
				.map(ordem -> ordem.withProperty(ORDENACOES.get(ordem.getProperty())))
				.toList());
		if (ordenacao.isUnsorted()) {
			// Sem ordenação pedida: a ordem padrão (prazo e prioridade, HU21) fica com o repositório.
			return PageRequest.of(pagina.getPageNumber(), pagina.getPageSize());
		}
		// Desempate estável, para a paginação não repetir nem pular atividades.
		return PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), ordenacao.and(Sort.by("id")));
	}

	private static final String NENHUM = "nenhum";

	private static final String MINHAS = "minhas";

	/** {@code eu} → o usuário do token; senão, o ID informado; ausente → sem filtro. */
	private UUID responsavel(String valor) {
		if (ehValor(valor, "eu")) {
			return tenantContext.usuarioAtual();
		}
		return id(valor, "responsavel", "\"eu\", \"nenhum\" ou o ID de um usuário");
	}

	private static boolean ehValor(String valor, String esperado) {
		return valor != null && valor.strip().equalsIgnoreCase(esperado);
	}

	/** O ID informado no filtro; ausente → sem filtro. */
	private static UUID id(String valor, String filtro, String aceitos) {
		if (valor == null || valor.isBlank()) {
			return null;
		}
		try {
			return UUID.fromString(valor.strip());
		}
		catch (IllegalArgumentException invalido) {
			throw new ValidacaoException("O filtro " + filtro + " aceita " + aceitos + ".");
		}
	}

}
