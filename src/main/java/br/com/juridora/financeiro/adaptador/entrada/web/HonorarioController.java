package br.com.juridora.financeiro.adaptador.entrada.web;

import java.net.URI;
import java.util.Map;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.casodeuso.AlterarHonorarioCasoDeUso;
import br.com.juridora.financeiro.aplicacao.casodeuso.ExcluirHonorarioCasoDeUso;
import br.com.juridora.financeiro.aplicacao.casodeuso.RegistrarHonorarioCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.ConsultarHonorariosCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoHonorario;
import br.com.juridora.financeiro.dominio.modelo.FiltroHonorarios;
import br.com.juridora.financeiro.dominio.modelo.TipoHonorario;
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
 * Honorários do escritório (HU22, RF25). Ler exige {@code FINANCEIRO_VISUALIZAR}; registrar,
 * {@code FINANCEIRO_CRIAR}; editar, {@code FINANCEIRO_EDITAR}; excluir, {@code FINANCEIRO_EXCLUIR}
 * (Matriz de Permissões). O escritório vem do token; honorário de outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/financeiro/honorarios")
@Tag(name = "Financeiro", description = "Financeiro do escritório: honorários, contas, pagamentos, receitas e despesas")
class HonorarioController {

	/** Campos aceitos em {@code sort} → propriedade da entidade; os demais são ignorados. */
	private static final Map<String, String> ORDENACOES = Map.of("descricao", "descricao", "valor", "valor",
			"criadoEm", "createdAt");

	private static final Sort ORDEM_PADRAO = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"));

	private final ConsultarHonorariosCasoDeUso consultar;

	private final RegistrarHonorarioCasoDeUso registrar;

	private final AlterarHonorarioCasoDeUso alterar;

	private final ExcluirHonorarioCasoDeUso excluir;

	HonorarioController(ConsultarHonorariosCasoDeUso consultar, RegistrarHonorarioCasoDeUso registrar,
			AlterarHonorarioCasoDeUso alterar, ExcluirHonorarioCasoDeUso excluir) {
		this.consultar = consultar;
		this.registrar = registrar;
		this.alterar = alterar;
		this.excluir = excluir;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	@Operation(summary = "Lista os honorários",
			description = "Do registrado mais recente para o mais antigo. clienteId e processoId filtram pelo vínculo; "
					+ "tipo, pela forma de cobrança; contratoId, pelo contrato (HU31). sort aceita descricao, valor e criadoEm.")
	PagedModel<HonorarioResponse> listar(@RequestParam(required = false) UUID clienteId,
			@RequestParam(required = false) UUID processoId,
			@RequestParam(required = false) TipoHonorario tipo,
			@RequestParam(required = false) UUID contratoId,
			@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		FiltroHonorarios filtro = new FiltroHonorarios(clienteId, processoId, tipo, contratoId);
		return new PagedModel<>(consultar.listar(filtro, comOrdenacaoPermitida(pagina)).map(HonorarioResponse::de));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	HonorarioResponse buscar(@PathVariable UUID id) {
		return HonorarioResponse.de(consultar.buscar(id));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('FINANCEIRO_CRIAR')")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Registra um honorário",
			description = "Cliente ativo e processo não desativado, obrigatórios; o processo precisa ter o "
					+ "cliente entre os seus. Valor total maior que zero, com até duas casas decimais. "
					+ "contratoId opcional: contrato vigente do mesmo cliente, somando até o valor dele (HU31).")
	ResponseEntity<HonorarioResponse> registrar(@Valid @RequestBody HonorarioRequest request) {
		DadosDoHonorario novo = registrar.registrar(request.paraComando());
		return ResponseEntity.created(URI.create("/api/financeiro/honorarios/" + novo.id()))
				.body(HonorarioResponse.de(novo));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Substitui os dados do honorário",
			description = "Com contas a receber, não muda de cliente nem fica abaixo da soma delas.")
	HonorarioResponse alterar(@PathVariable UUID id, @Valid @RequestBody HonorarioRequest request) {
		return HonorarioResponse.de(alterar.alterar(id, request.paraComando()));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EXCLUIR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void excluir(@PathVariable UUID id) {
		excluir.excluir(id);
	}

	private static Pageable comOrdenacaoPermitida(Pageable pagina) {
		Sort ordenacao = Sort.by(pagina.getSort().stream()
				.filter(ordem -> ORDENACOES.containsKey(ordem.getProperty()))
				.map(ordem -> ordem.withProperty(ORDENACOES.get(ordem.getProperty())))
				.toList());
		// Desempate estável, para a paginação não repetir nem pular honorários.
		Sort efetiva = ordenacao.isUnsorted() ? ORDEM_PADRAO : ordenacao.and(Sort.by("id"));
		return PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), efetiva);
	}

}
