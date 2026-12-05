package br.com.juridora.financeiro.adaptador.entrada.web;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.casodeuso.CategoriasCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.ConsultarClassificacoesCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaCategoria;
import br.com.juridora.financeiro.dominio.modelo.Categoria;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Categorias de receitas e de despesas do escritório (HU31, RF32). Ler exige
 * {@code FINANCEIRO_VISUALIZAR}; criar, {@code FINANCEIRO_CRIAR}; renomear, {@code FINANCEIRO_EDITAR};
 * excluir, {@code FINANCEIRO_EXCLUIR}. Categoria de outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/financeiro/categorias")
@Tag(name = "Financeiro", description = "Financeiro do escritório: honorários, contas, pagamentos, receitas e despesas")
class CategoriaController {

	private final ConsultarClassificacoesCasoDeUso consultar;

	private final CategoriasCasoDeUso categorias;

	CategoriaController(ConsultarClassificacoesCasoDeUso consultar, CategoriasCasoDeUso categorias) {
		this.consultar = consultar;
		this.categorias = categorias;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	@Operation(summary = "Lista as categorias",
			description = "Em ordem de nome; tipo (RECEITA ou DESPESA) traz só as de um tipo.")
	List<CategoriaResponse> listar(@RequestParam(required = false) TipoCategoria tipo) {
		return consultar.listarCategorias(tipo).stream().map(CategoriaResponse::de).toList();
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	CategoriaResponse buscar(@PathVariable UUID id) {
		return CategoriaResponse.de(consultar.buscarCategoria(id));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('FINANCEIRO_CRIAR')")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Cria uma categoria",
			description = "Nome único por tipo no escritório, sem diferenciar maiúsculas (409). O tipo não muda depois.")
	ResponseEntity<CategoriaResponse> criar(@Valid @RequestBody CriarCategoriaRequest request) {
		DadosDaCategoria nova = categorias.criar(request.nome(), request.tipo());
		return ResponseEntity.created(URI.create("/api/financeiro/categorias/" + nova.id()))
				.body(CategoriaResponse.de(nova));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Renomeia a categoria", description = "As contas e os lançamentos dela continuam com ela.")
	CategoriaResponse renomear(@PathVariable UUID id, @Valid @RequestBody NomeRequest request) {
		return CategoriaResponse.de(categorias.renomear(id, request.nome()));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EXCLUIR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui a categoria",
			description = "Só sem uso: se alguma conta, receita ou despesa a usar, 422 (reclassifique-as antes).")
	void excluir(@PathVariable UUID id) {
		categorias.excluir(id);
	}

	/** Corpo de {@code POST /api/financeiro/categorias}. */
	record CriarCategoriaRequest(
			@Schema(example = "Honorários")
			@NotBlank(message = "O nome da categoria é obrigatório.")
			@Size(max = Categoria.TAMANHO_NOME, message = "O nome da categoria deve ter até {max} caracteres.")
			String nome,

			@Schema(description = "RECEITA ou DESPESA; não muda depois")
			@NotNull(message = "O tipo da categoria é obrigatório (RECEITA ou DESPESA).")
			TipoCategoria tipo) {
	}

	/** Corpo de {@code PUT /api/financeiro/categorias/{id}}. */
	record NomeRequest(
			@Schema(example = "Honorários contratuais")
			@NotBlank(message = "O nome da categoria é obrigatório.")
			@Size(max = Categoria.TAMANHO_NOME, message = "O nome da categoria deve ter até {max} caracteres.")
			String nome) {
	}

	/** Categoria nas respostas. */
	record CategoriaResponse(UUID id, String nome, TipoCategoria tipo, @Nullable UUID criadoPor, Instant criadoEm,
			Instant atualizadoEm) {

		static CategoriaResponse de(DadosDaCategoria categoria) {
			return new CategoriaResponse(categoria.id(), categoria.nome(), categoria.tipo(), categoria.criadoPor(),
					categoria.criadoEm(), categoria.atualizadoEm());
		}

	}

}
