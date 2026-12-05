package br.com.juridora.financeiro.adaptador.entrada.web;

import java.net.URI;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.casodeuso.AlterarContaReceberCasoDeUso;
import br.com.juridora.financeiro.aplicacao.casodeuso.CancelarContaCasoDeUso;
import br.com.juridora.financeiro.aplicacao.casodeuso.ClassificarContaCasoDeUso;
import br.com.juridora.financeiro.aplicacao.casodeuso.ExcluirContaCasoDeUso;
import br.com.juridora.financeiro.aplicacao.casodeuso.RegistrarContaReceberCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.ConsultarContasCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaReceber;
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
 * Contas a receber do escritório (HU23, RF28). Ler exige {@code FINANCEIRO_VISUALIZAR}; registrar,
 * {@code FINANCEIRO_CRIAR}; editar e cancelar, {@code FINANCEIRO_EDITAR}; excluir,
 * {@code FINANCEIRO_EXCLUIR} (Matriz de Permissões). O escritório vem do token; conta de outro
 * escritório responde 404.
 */
@RestController
@RequestMapping("/api/financeiro/contas-receber")
@Tag(name = "Financeiro", description = "Financeiro do escritório: honorários, contas, pagamentos, receitas e despesas")
class ContaReceberController {

	private final ConsultarContasCasoDeUso consultar;

	private final RegistrarContaReceberCasoDeUso registrar;

	private final AlterarContaReceberCasoDeUso alterar;

	private final CancelarContaCasoDeUso cancelar;

	private final ClassificarContaCasoDeUso classificar;

	private final ExcluirContaCasoDeUso excluir;

	ContaReceberController(ConsultarContasCasoDeUso consultar, RegistrarContaReceberCasoDeUso registrar,
			AlterarContaReceberCasoDeUso alterar, CancelarContaCasoDeUso cancelar,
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
	@Operation(summary = "Lista as contas a receber",
			description = "Do vencimento mais próximo para o mais distante. status aceita um ou mais de ABERTA, "
					+ "ATRASADA (aberta vencida), PAGA e CANCELADA; vencimentoDe e vencimentoAte limitam o período; "
					+ "clienteId e honorarioId filtram pelo vínculo; categoriaId e centroCustoId, pela classificação "
					+ "(HU31); parcelamentoId traz só as parcelas do parcelamento (HU31). sort aceita vencimento, valor, "
					+ "descricao e criadoEm.")
	PagedModel<ContaReceberResponse> listar(@RequestParam(required = false) Set<StatusConta> status,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate vencimentoDe,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate vencimentoAte,
			@RequestParam(required = false) UUID clienteId,
			@RequestParam(required = false) UUID honorarioId,
			@RequestParam(required = false) UUID categoriaId,
			@RequestParam(required = false) UUID centroCustoId,
			@RequestParam(required = false) UUID parcelamentoId,
			@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		FiltroContas filtro = new FiltroContas(status, vencimentoDe, vencimentoAte, clienteId, honorarioId, null,
				categoriaId, centroCustoId, parcelamentoId);
		return new PagedModel<>(consultar.listarReceber(filtro, OrdenacaoDeContas.permitida(pagina))
				.map(ContaReceberResponse::de));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	ContaReceberResponse buscar(@PathVariable UUID id) {
		return ContaReceberResponse.de(consultar.buscarReceber(id));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('FINANCEIRO_CRIAR')")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Registra uma conta a receber",
			description = "Cliente ativo obrigatório. Honorário opcional, do mesmo cliente; as contas não canceladas "
					+ "dele somam até o valor total. Valor maior que zero, com até duas casas decimais.")
	ResponseEntity<ContaReceberResponse> registrar(@Valid @RequestBody ContaReceberRequest request) {
		DadosDaContaReceber nova = registrar.registrar(request.paraComando());
		return ResponseEntity.created(URI.create("/api/financeiro/contas-receber/" + nova.id()))
				.body(ContaReceberResponse.de(nova));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Substitui os dados da conta a receber",
			description = "Só aberta ou atrasada (RN21). Honorário, categoria ou centro de custo ausente desvincula; "
					+ "a classificação nova passa também às receitas já geradas pelos recebimentos. A parcela de um "
					+ "parcelamento mantém o cliente e o honorário (HU31).")
	ContaReceberResponse alterar(@PathVariable UUID id, @Valid @RequestBody ContaReceberRequest request) {
		return ContaReceberResponse.de(alterar.alterar(id, request.paraComando()));
	}

	@PutMapping("/{id}/classificacao")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Classifica a conta a receber",
			description = "Substitui só a categoria (de receita) e o centro de custo, em qualquer status, inclusive "
					+ "paga ou cancelada (HU31); ausente tira. As receitas já geradas pelos recebimentos acompanham.")
	ContaReceberResponse classificar(@PathVariable UUID id, @Valid @RequestBody ClassificacaoRequest request) {
		return ContaReceberResponse.de(classificar.classificarReceber(id, request.paraClassificacao()));
	}

	@PostMapping("/{id}/cancelar")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Cancela a conta a receber",
			description = "Aberta ou atrasada passa a CANCELADA e sai da soma do honorário; já cancelada fica como está.")
	ContaReceberResponse cancelar(@PathVariable UUID id) {
		return ContaReceberResponse.de(cancelar.cancelarReceber(id));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EXCLUIR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui a conta a receber",
			description = "Sem recebimentos. A parcela de um parcelamento só sai com ele inteiro (HU31).")
	void excluir(@PathVariable UUID id) {
		excluir.excluirReceber(id);
	}

}
