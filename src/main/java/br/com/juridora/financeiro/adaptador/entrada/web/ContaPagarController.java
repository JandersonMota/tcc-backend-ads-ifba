package br.com.juridora.financeiro.adaptador.entrada.web;

import java.net.URI;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.casodeuso.AlterarContaPagarCasoDeUso;
import br.com.juridora.financeiro.aplicacao.casodeuso.CancelarContaCasoDeUso;
import br.com.juridora.financeiro.aplicacao.casodeuso.ClassificarContaCasoDeUso;
import br.com.juridora.financeiro.aplicacao.casodeuso.ExcluirContaCasoDeUso;
import br.com.juridora.financeiro.aplicacao.casodeuso.RegistrarContaPagarCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.ConsultarContasCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaPagar;
import br.com.juridora.financeiro.dominio.modelo.FiltroContas;
import br.com.juridora.financeiro.dominio.modelo.StatusConta;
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
 * Contas a pagar do escritório (HU23, RF29). Ler exige {@code FINANCEIRO_VISUALIZAR}; registrar,
 * {@code FINANCEIRO_CRIAR}; editar e cancelar, {@code FINANCEIRO_EDITAR}; excluir,
 * {@code FINANCEIRO_EXCLUIR} (Matriz de Permissões). O escritório vem do token; conta de outro
 * escritório responde 404.
 */
@RestController
@RequestMapping("/api/financeiro/contas-pagar")
@Tag(name = "Financeiro", description = "Financeiro do escritório: honorários, contas, pagamentos, receitas e despesas")
class ContaPagarController {

	private final ConsultarContasCasoDeUso consultar;

	private final RegistrarContaPagarCasoDeUso registrar;

	private final AlterarContaPagarCasoDeUso alterar;

	private final CancelarContaCasoDeUso cancelar;

	private final ClassificarContaCasoDeUso classificar;

	private final ExcluirContaCasoDeUso excluir;

	ContaPagarController(ConsultarContasCasoDeUso consultar, RegistrarContaPagarCasoDeUso registrar,
			AlterarContaPagarCasoDeUso alterar, CancelarContaCasoDeUso cancelar,
			ClassificarContaCasoDeUso classificar, ExcluirContaCasoDeUso excluir) {
		this.consultar = consultar;
		this.registrar = registrar;
		this.alterar = alterar;
		this.cancelar = cancelar;
		this.classificar = classificar;
		this.excluir = excluir;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	@Operation(summary = "Lista as contas a pagar",
			description = "Do vencimento mais próximo para o mais distante. status aceita um ou mais de ABERTA, "
					+ "ATRASADA (aberta vencida), PAGA e CANCELADA; vencimentoDe e vencimentoAte limitam o período; "
					+ "busca procura no fornecedor e na descrição; categoriaId e centroCustoId filtram pela "
					+ "classificação (HU31); parcelamentoId traz só as parcelas do parcelamento (HU31). sort aceita "
					+ "vencimento, valor, descricao e criadoEm.")
	PagedModel<ContaPagarResponse> listar(@RequestParam(required = false) Set<StatusConta> status,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate vencimentoDe,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate vencimentoAte,
			@RequestParam(required = false) String busca,
			@RequestParam(required = false) UUID categoriaId,
			@RequestParam(required = false) UUID centroCustoId,
			@RequestParam(required = false) UUID parcelamentoId,
			@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		FiltroContas filtro = new FiltroContas(status, vencimentoDe, vencimentoAte, null, null, busca, categoriaId,
				centroCustoId, parcelamentoId);
		return new PagedModel<>(consultar.listarPagar(filtro, OrdenacaoDeContas.permitida(pagina))
				.map(ContaPagarResponse::de));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	ContaPagarResponse buscar(@PathVariable UUID id) {
		return ContaPagarResponse.de(consultar.buscarPagar(id));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('FINANCEIRO_CRIAR')")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Registra uma conta a pagar",
			description = "Fornecedor, descrição, valor maior que zero (até duas casas decimais) e vencimento.")
	ResponseEntity<ContaPagarResponse> registrar(@Valid @RequestBody ContaPagarRequest request) {
		DadosDaContaPagar nova = registrar.registrar(request.paraComando());
		return ResponseEntity.created(URI.create("/api/financeiro/contas-pagar/" + nova.id()))
				.body(ContaPagarResponse.de(nova));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Substitui os dados da conta a pagar",
			description = "Só aberta ou atrasada (RN21). Categoria ou centro de custo ausente desvincula; a "
					+ "classificação nova passa também às despesas já geradas pelos pagamentos.")
	ContaPagarResponse alterar(@PathVariable UUID id, @Valid @RequestBody ContaPagarRequest request) {
		return ContaPagarResponse.de(alterar.alterar(id, request.paraComando()));
	}

	@PutMapping("/{id}/classificacao")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Classifica a conta a pagar",
			description = "Substitui só a categoria (de despesa) e o centro de custo, em qualquer status, inclusive "
					+ "paga ou cancelada (HU31); ausente tira. As despesas já geradas pelos pagamentos acompanham.")
	ContaPagarResponse classificar(@PathVariable UUID id, @Valid @RequestBody ClassificacaoRequest request) {
		return ContaPagarResponse.de(classificar.classificarPagar(id, request.paraClassificacao()));
	}

	@PostMapping("/{id}/cancelar")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Cancela a conta a pagar",
			description = "Aberta ou atrasada passa a CANCELADA; já cancelada fica como está.")
	ContaPagarResponse cancelar(@PathVariable UUID id) {
		return ContaPagarResponse.de(cancelar.cancelarPagar(id));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EXCLUIR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui a conta a pagar",
			description = "Sem pagamentos. A parcela de um parcelamento só sai com ele inteiro (HU31).")
	void excluir(@PathVariable UUID id) {
		excluir.excluirPagar(id);
	}

}
