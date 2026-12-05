package br.com.juridora.financeiro.adaptador.entrada.web;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.casodeuso.CentrosCustoCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.ConsultarClassificacoesCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoCentroCusto;
import br.com.juridora.financeiro.dominio.modelo.CentroCusto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Centros de custo do escritório (HU31, RF33). Ler exige {@code FINANCEIRO_VISUALIZAR}; criar,
 * {@code FINANCEIRO_CRIAR}; renomear, {@code FINANCEIRO_EDITAR}; excluir, {@code FINANCEIRO_EXCLUIR}.
 * Centro de custo de outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/financeiro/centros-custo")
@Tag(name = "Financeiro", description = "Financeiro do escritório: honorários, contas, pagamentos, receitas e despesas")
class CentroCustoController {

	private final ConsultarClassificacoesCasoDeUso consultar;

	private final CentrosCustoCasoDeUso centros;

	CentroCustoController(ConsultarClassificacoesCasoDeUso consultar, CentrosCustoCasoDeUso centros) {
		this.consultar = consultar;
		this.centros = centros;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	@Operation(summary = "Lista os centros de custo", description = "Em ordem de nome.")
	List<CentroCustoResponse> listar() {
		return consultar.listarCentrosCusto().stream().map(CentroCustoResponse::de).toList();
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	CentroCustoResponse buscar(@PathVariable UUID id) {
		return CentroCustoResponse.de(consultar.buscarCentroCusto(id));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('FINANCEIRO_CRIAR')")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Cria um centro de custo",
			description = "Nome único no escritório, sem diferenciar maiúsculas (409).")
	ResponseEntity<CentroCustoResponse> criar(@Valid @RequestBody CentroCustoRequest request) {
		DadosDoCentroCusto novo = centros.criar(request.nome());
		return ResponseEntity.created(URI.create("/api/financeiro/centros-custo/" + novo.id()))
				.body(CentroCustoResponse.de(novo));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Renomeia o centro de custo", description = "As contas e os lançamentos dele continuam com ele.")
	CentroCustoResponse renomear(@PathVariable UUID id, @Valid @RequestBody CentroCustoRequest request) {
		return CentroCustoResponse.de(centros.renomear(id, request.nome()));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EXCLUIR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui o centro de custo",
			description = "Só sem uso: se alguma conta, receita ou despesa o usar, 422 (reclassifique-as antes).")
	void excluir(@PathVariable UUID id) {
		centros.excluir(id);
	}

	/** Corpo de {@code POST} e {@code PUT} em {@code /api/financeiro/centros-custo}. */
	record CentroCustoRequest(
			@Schema(example = "Trabalhista")
			@NotBlank(message = "O nome do centro de custo é obrigatório.")
			@Size(max = CentroCusto.TAMANHO_NOME, message = "O nome do centro de custo deve ter até {max} caracteres.")
			String nome) {
	}

	/** Centro de custo nas respostas. */
	record CentroCustoResponse(UUID id, String nome, @Nullable UUID criadoPor, Instant criadoEm, Instant atualizadoEm) {

		static CentroCustoResponse de(DadosDoCentroCusto centro) {
			return new CentroCustoResponse(centro.id(), centro.nome(), centro.criadoPor(), centro.criadoEm(),
					centro.atualizadoEm());
		}

	}

}
