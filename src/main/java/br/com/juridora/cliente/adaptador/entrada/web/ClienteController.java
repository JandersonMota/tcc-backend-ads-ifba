package br.com.juridora.cliente.adaptador.entrada.web;

import java.net.URI;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.cliente.aplicacao.DadosCliente;
import br.com.juridora.cliente.aplicacao.GestaoClientesServico;
import br.com.juridora.cliente.dominio.FiltroClientes;
import br.com.juridora.cliente.dominio.SituacaoCliente;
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
 * Clientes do escritório (HU13). Ler exige {@code CLIENTE_VISUALIZAR}; cadastrar,
 * {@code CLIENTE_CRIAR}; editar, desativar e reativar, {@code CLIENTE_EDITAR}; excluir,
 * {@code CLIENTE_EXCLUIR} (Matriz de Permissões). O escritório vem do token; cliente de outro
 * escritório responde 404.
 */
@RestController
@RequestMapping("/api/clientes")
@Tag(name = "Clientes", description = "Clientes PF e PJ do escritório: cadastro, edição, desativação e exclusão")
class ClienteController {

	/** Campos aceitos em {@code sort}; os demais são ignorados. */
	private static final Set<String> ORDENACOES = Set.of("nome", "tipo", "documento");

	private final GestaoClientesServico gestao;

	ClienteController(GestaoClientesServico gestao) {
		this.gestao = gestao;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('CLIENTE_VISUALIZAR')")
	@Operation(summary = "Lista os clientes",
			description = "Por padrão só os ativos. busca: trecho do nome ou do documento (com ou sem pontuação).")
	PagedModel<ClienteResponse> listar(@RequestParam(required = false) String busca,
			@RequestParam(required = false) SituacaoCliente situacao,
			@ParameterObject @PageableDefault(size = 20, sort = "nome") Pageable pagina) {
		return new PagedModel<>(gestao.listar(new FiltroClientes(busca, situacao), comOrdenacaoPermitida(pagina))
				.map(ClienteResponse::de));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('CLIENTE_VISUALIZAR')")
	ClienteResponse buscar(@PathVariable UUID id) {
		return ClienteResponse.de(gestao.buscar(id));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('CLIENTE_CRIAR')")
	@ResponseStatus(HttpStatus.CREATED)
	ResponseEntity<ClienteResponse> cadastrar(@Valid @RequestBody ClienteRequest request) {
		DadosCliente novo = gestao.cadastrar(request.paraComando());
		return ResponseEntity.created(URI.create("/api/clientes/" + novo.id())).body(ClienteResponse.de(novo));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('CLIENTE_EDITAR')")
	ClienteResponse alterar(@PathVariable UUID id, @Valid @RequestBody ClienteRequest request) {
		return ClienteResponse.de(gestao.alterar(id, request.paraComando()));
	}

	@PostMapping("/{id}/desativar")
	@PreAuthorize("hasAuthority('CLIENTE_EDITAR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void desativar(@PathVariable UUID id) {
		gestao.desativar(id);
	}

	@PostMapping("/{id}/reativar")
	@PreAuthorize("hasAuthority('CLIENTE_EDITAR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void reativar(@PathVariable UUID id) {
		gestao.reativar(id);
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAuthority('CLIENTE_EXCLUIR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void excluir(@PathVariable UUID id) {
		gestao.excluir(id);
	}

	private static Pageable comOrdenacaoPermitida(Pageable pagina) {
		Sort ordenacao = Sort.by(pagina.getSort().filter(ordem -> ORDENACOES.contains(ordem.getProperty())).toList());
		if (ordenacao.isUnsorted()) {
			ordenacao = Sort.by("nome");
		}
		// Desempate estável entre homônimos, para a paginação não repetir nem pular clientes.
		return PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), ordenacao.and(Sort.by("id")));
	}

}
