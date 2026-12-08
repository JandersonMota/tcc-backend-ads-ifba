package br.com.juridora.processo.adaptador.entrada.web;

import java.net.URI;
import java.util.Map;
import java.util.UUID;

import br.com.juridora.processo.aplicacao.casodeuso.AlterarProcessoCasoDeUso;
import br.com.juridora.processo.aplicacao.casodeuso.CadastrarProcessoCasoDeUso;
import br.com.juridora.processo.aplicacao.casodeuso.ExcluirProcessoCasoDeUso;
import br.com.juridora.processo.aplicacao.casodeuso.MudarStatusDoProcessoCasoDeUso;
import br.com.juridora.processo.aplicacao.consulta.ConsultarProcessosCasoDeUso;
import br.com.juridora.processo.aplicacao.consulta.DadosProcesso;
import br.com.juridora.processo.dominio.modelo.FiltroProcessos;
import br.com.juridora.processo.dominio.modelo.StatusProcesso;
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
 * Processos do escritório (HU14). Ler exige {@code PROCESSO_VISUALIZAR}; cadastrar,
 * {@code PROCESSO_CRIAR}; editar e mudar o status (suspender, desativar, reativar),
 * {@code PROCESSO_EDITAR}; excluir, {@code PROCESSO_EXCLUIR} (Matriz de Permissões). O
 * escritório vem do token; processo de outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/processos")
@Tag(name = "Processos", description = "Processos do escritório: cadastro, edição, status e exclusão")
class ProcessoController {

	/** Campos aceitos em {@code sort} → propriedade da entidade; os demais são ignorados. */
	private static final Map<String, String> ORDENACOES = Map.of("numeroCnj", "numeroCnj", "tribunal", "tribunal",
			"status", "status", "dataDistribuicao", "dataDistribuicao", "cadastradoEm", "createdAt");

	private final ConsultarProcessosCasoDeUso consultar;

	private final CadastrarProcessoCasoDeUso cadastrar;

	private final AlterarProcessoCasoDeUso alterar;

	private final MudarStatusDoProcessoCasoDeUso mudarStatus;

	private final ExcluirProcessoCasoDeUso excluir;

	ProcessoController(ConsultarProcessosCasoDeUso consultar, CadastrarProcessoCasoDeUso cadastrar,
			AlterarProcessoCasoDeUso alterar, MudarStatusDoProcessoCasoDeUso mudarStatus,
			ExcluirProcessoCasoDeUso excluir) {
		this.consultar = consultar;
		this.cadastrar = cadastrar;
		this.alterar = alterar;
		this.mudarStatus = mudarStatus;
		this.excluir = excluir;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('PROCESSO_VISUALIZAR')")
	@Operation(summary = "Lista os processos",
			description = "Todos os status, do cadastrado mais recente ao mais antigo, salvo outra ordenação. "
					+ "busca: trecho do número CNJ (com ou sem pontuação), da classe, do assunto ou do nome de um cliente vinculado. "
					+ "sort aceita numeroCnj, tribunal, status, dataDistribuicao e cadastradoEm.")
	PagedModel<ProcessoResponse> listar(@RequestParam(required = false) String busca,
			@RequestParam(required = false) StatusProcesso status,
			@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		return new PagedModel<>(consultar.listar(new FiltroProcessos(busca, status), comOrdenacaoPermitida(pagina))
				.map(ProcessoResponse::de));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('PROCESSO_VISUALIZAR')")
	ProcessoResponse buscar(@PathVariable UUID id) {
		return ProcessoResponse.de(consultar.buscar(id));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('PROCESSO_CRIAR')")
	@ResponseStatus(HttpStatus.CREATED)
	ResponseEntity<ProcessoResponse> cadastrar(@Valid @RequestBody ProcessoRequest request) {
		DadosProcesso novo = cadastrar.cadastrar(request.paraComando());
		return ResponseEntity.created(URI.create("/api/processos/" + novo.id())).body(ProcessoResponse.de(novo));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	ProcessoResponse alterar(@PathVariable UUID id, @Valid @RequestBody ProcessoRequest request) {
		return ProcessoResponse.de(alterar.alterar(id, request.paraComando()));
	}

	@PostMapping("/{id}/suspender")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void suspender(@PathVariable UUID id) {
		mudarStatus.mudarStatus(id, StatusProcesso.SUSPENSO);
	}

	@PostMapping("/{id}/desativar")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void desativar(@PathVariable UUID id) {
		mudarStatus.mudarStatus(id, StatusProcesso.DESATIVADO);
	}

	@PostMapping("/{id}/reativar")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@Operation(summary = "Volta o processo para ATIVO", description = "Vale para suspenso e para desativado.")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void reativar(@PathVariable UUID id) {
		mudarStatus.mudarStatus(id, StatusProcesso.ATIVO);
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAuthority('PROCESSO_EXCLUIR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void excluir(@PathVariable UUID id) {
		excluir.excluir(id);
	}

	/** Só os campos de {@link #ORDENACOES}; também usada nos processos do cliente (HU17). */
	static Pageable comOrdenacaoPermitida(Pageable pagina) {
		Sort ordenacao = Sort.by(pagina.getSort().stream()
				.filter(ordem -> ORDENACOES.containsKey(ordem.getProperty()))
				.map(ordem -> ordem.withProperty(ORDENACOES.get(ordem.getProperty())))
				.toList());
		if (ordenacao.isUnsorted()) {
			ordenacao = Sort.by(Sort.Direction.DESC, "createdAt");
		}
		// Desempate estável, para a paginação não repetir nem pular processos.
		return PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), ordenacao.and(Sort.by("id")));
	}

}
