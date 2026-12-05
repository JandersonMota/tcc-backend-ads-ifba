package br.com.juridora.financeiro.adaptador.entrada.web;

import java.net.URI;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.casodeuso.LancamentosAvulsosCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.ConsultarLancamentosCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoLancamento;
import br.com.juridora.financeiro.dominio.modelo.FiltroLancamentos;
import br.com.juridora.financeiro.dominio.modelo.OrigemLancamento;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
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
 * Despesas do escritório (HU25, RF27): as avulsas e as geradas por pagamento de conta a pagar
 * (RN19). Ler exige {@code FINANCEIRO_VISUALIZAR}; registrar, {@code FINANCEIRO_CRIAR}; editar,
 * {@code FINANCEIRO_EDITAR}; excluir, {@code FINANCEIRO_EXCLUIR}. Despesa de outro escritório
 * responde 404.
 */
@RestController
@RequestMapping("/api/financeiro/despesas")
@Tag(name = "Financeiro", description = "Financeiro do escritório: honorários, contas, pagamentos, receitas e despesas")
class DespesaController {

	private final ConsultarLancamentosCasoDeUso consultar;

	private final LancamentosAvulsosCasoDeUso avulsos;

	DespesaController(ConsultarLancamentosCasoDeUso consultar, LancamentosAvulsosCasoDeUso avulsos) {
		this.consultar = consultar;
		this.avulsos = avulsos;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	@Operation(summary = "Lista as despesas",
			description = "Da data mais recente para a mais antiga. dataDe e dataAte limitam o período; origem "
					+ "(AVULSA ou PAGAMENTO) separa as lançadas à mão das geradas por pagamento de conta; categoriaId "
					+ "e centroCustoId filtram pela classificação (HU31). sort aceita data, valor, descricao e criadoEm.")
	PagedModel<LancamentoResponse> listar(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataDe,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataAte,
			@RequestParam(required = false) OrigemLancamento origem,
			@RequestParam(required = false) UUID categoriaId,
			@RequestParam(required = false) UUID centroCustoId,
			@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		FiltroLancamentos filtro = new FiltroLancamentos(dataDe, dataAte, origem, categoriaId, centroCustoId);
		return new PagedModel<>(consultar.listarDespesas(filtro, OrdenacaoDeLancamentos.permitida(pagina))
				.map(LancamentoResponse::de));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	LancamentoResponse buscar(@PathVariable UUID id) {
		return LancamentoResponse.de(consultar.buscarDespesa(id));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('FINANCEIRO_CRIAR')")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Registra uma despesa avulsa",
			description = "Descrição, valor maior que zero (até duas casas decimais) e data, que não pode ser futura.")
	ResponseEntity<LancamentoResponse> registrar(@Valid @RequestBody LancamentoRequest request) {
		DadosDoLancamento nova = avulsos.registrarDespesa(request.paraComando());
		return ResponseEntity.created(URI.create("/api/financeiro/despesas/" + nova.id()))
				.body(LancamentoResponse.de(nova));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Substitui os dados da despesa avulsa",
			description = "A gerada por pagamento de conta não é editada aqui (422): estorne o pagamento na conta.")
	LancamentoResponse alterar(@PathVariable UUID id, @Valid @RequestBody LancamentoRequest request) {
		return LancamentoResponse.de(avulsos.alterarDespesa(id, request.paraComando()));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EXCLUIR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui a despesa avulsa",
			description = "A gerada por pagamento de conta não é excluída aqui (422): estorne o pagamento na conta.")
	void excluir(@PathVariable UUID id) {
		avulsos.excluirDespesa(id);
	}

}
