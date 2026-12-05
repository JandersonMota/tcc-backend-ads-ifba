package br.com.juridora.financeiro.adaptador.entrada.web;

import java.net.URI;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.casodeuso.ContratosCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.ConsultarContratosCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoContrato;
import br.com.juridora.financeiro.dominio.modelo.FiltroContratos;
import br.com.juridora.financeiro.dominio.modelo.StatusContrato;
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
 * Contratos com clientes (HU31, RF31). Ler exige {@code FINANCEIRO_VISUALIZAR}; registrar,
 * {@code FINANCEIRO_CRIAR}; editar e mudar o status, {@code FINANCEIRO_EDITAR}; excluir,
 * {@code FINANCEIRO_EXCLUIR} (Matriz de Permissões). O escritório vem do token; contrato de outro
 * escritório responde 404.
 */
@RestController
@RequestMapping("/api/financeiro/contratos")
@Tag(name = "Financeiro", description = "Financeiro do escritório: honorários, contas, pagamentos, receitas e despesas")
class ContratoController {

	/** Campos aceitos em {@code sort} → propriedade da entidade; os demais são ignorados. */
	private static final Map<String, String> ORDENACOES = Map.of("inicio", "inicio", "fim", "fim", "valor", "valor",
			"objeto", "objeto", "criadoEm", "createdAt");

	private static final Sort ORDEM_PADRAO = Sort.by(Sort.Order.desc("inicio"), Sort.Order.desc("createdAt"),
			Sort.Order.asc("id"));

	private final ConsultarContratosCasoDeUso consultar;

	private final ContratosCasoDeUso contratos;

	ContratoController(ConsultarContratosCasoDeUso consultar, ContratosCasoDeUso contratos) {
		this.consultar = consultar;
		this.contratos = contratos;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	@Operation(summary = "Lista os contratos",
			description = "Do início mais recente para o mais antigo. clienteId e processoId filtram pelo vínculo; "
					+ "status aceita um ou mais de VIGENTE, ENCERRADO e CANCELADO; vencido=true traz só os vigentes "
					+ "com o fim já passado (false, os demais). sort aceita inicio, fim, valor, objeto e criadoEm.")
	PagedModel<ContratoResponse> listar(@RequestParam(required = false) UUID clienteId,
			@RequestParam(required = false) UUID processoId,
			@RequestParam(required = false) Set<StatusContrato> status,
			@RequestParam(required = false) Boolean vencido,
			@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		FiltroContratos filtro = new FiltroContratos(clienteId, processoId, status, vencido);
		return new PagedModel<>(consultar.listar(filtro, comOrdenacaoPermitida(pagina)).map(ContratoResponse::de));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	ContratoResponse buscar(@PathVariable UUID id) {
		return ContratoResponse.de(consultar.buscar(id));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('FINANCEIRO_CRIAR')")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Registra um contrato",
			description = "Nasce VIGENTE. Cliente ativo obrigatório; processo opcional, não desativado e com o "
					+ "cliente entre os seus. Valor maior que zero, com até duas casas; fim, se houver, não antes do "
					+ "início.")
	ResponseEntity<ContratoResponse> registrar(@Valid @RequestBody ContratoRequest request) {
		DadosDoContrato novo = contratos.registrar(request.paraComando());
		return ResponseEntity.created(URI.create("/api/financeiro/contratos/" + novo.id()))
				.body(ContratoResponse.de(novo));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Substitui os dados do contrato",
			description = "Só o vigente. Com honorários, não muda de cliente nem de processo e o valor não fica "
					+ "abaixo da soma deles.")
	ContratoResponse alterar(@PathVariable UUID id, @Valid @RequestBody ContratoRequest request) {
		return ContratoResponse.de(contratos.alterar(id, request.paraComando()));
	}

	@PostMapping("/{id}/encerrar")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Encerra o contrato", description = "Vigente → ENCERRADO. Os honorários continuam nele.")
	ContratoResponse encerrar(@PathVariable UUID id) {
		return ContratoResponse.de(contratos.encerrar(id));
	}

	@PostMapping("/{id}/cancelar")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Cancela o contrato", description = "Vigente → CANCELADO. Os honorários continuam nele.")
	ContratoResponse cancelar(@PathVariable UUID id) {
		return ContratoResponse.de(contratos.cancelar(id));
	}

	@PostMapping("/{id}/reabrir")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Reabre o contrato", description = "Encerrado ou cancelado → VIGENTE.")
	ContratoResponse reabrir(@PathVariable UUID id) {
		return ContratoResponse.de(contratos.reabrir(id));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EXCLUIR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui o contrato", description = "Só sem honorários.")
	void excluir(@PathVariable UUID id) {
		contratos.excluir(id);
	}

	private static Pageable comOrdenacaoPermitida(Pageable pagina) {
		Sort ordenacao = Sort.by(pagina.getSort().stream()
				.filter(ordem -> ORDENACOES.containsKey(ordem.getProperty()))
				.map(ordem -> ordem.withProperty(ORDENACOES.get(ordem.getProperty())))
				.toList());
		// Desempate estável, para a paginação não repetir nem pular contratos.
		Sort efetiva = ordenacao.isUnsorted() ? ORDEM_PADRAO : ordenacao.and(Sort.by("id"));
		return PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), efetiva);
	}

}
