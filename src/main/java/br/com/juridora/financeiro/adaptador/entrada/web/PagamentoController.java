package br.com.juridora.financeiro.adaptador.entrada.web;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.casodeuso.EstornarPagamentoCasoDeUso;
import br.com.juridora.financeiro.aplicacao.casodeuso.RegistrarPagamentoCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.ConsultarContasCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoPagamento;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Pagamentos (baixas) das contas a receber e a pagar (HU24, RF30). Ler exige
 * {@code FINANCEIRO_VISUALIZAR}; registrar e estornar, {@code FINANCEIRO_PAGAMENTO_REGISTRAR}
 * (Matriz de Permissões). O escritório vem do token; conta de outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/financeiro")
@Tag(name = "Financeiro", description = "Financeiro do escritório: honorários, contas, pagamentos, receitas e despesas")
class PagamentoController {

	private static final String RECEBER = "/contas-receber/{contaId}/pagamentos";

	private static final String PAGAR = "/contas-pagar/{contaId}/pagamentos";

	private final ConsultarContasCasoDeUso consultar;

	private final RegistrarPagamentoCasoDeUso registrar;

	private final EstornarPagamentoCasoDeUso estornar;

	PagamentoController(ConsultarContasCasoDeUso consultar, RegistrarPagamentoCasoDeUso registrar,
			EstornarPagamentoCasoDeUso estornar) {
		this.consultar = consultar;
		this.registrar = registrar;
		this.estornar = estornar;
	}

	// --------------------------------------------------------- contas a receber

	@GetMapping(RECEBER)
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	@Operation(summary = "Lista os recebimentos da conta a receber", description = "Do mais antigo para o mais recente.")
	List<PagamentoResponse> listarPagamentosDaContaReceber(@PathVariable UUID contaId) {
		return PagamentoResponse.de(consultar.pagamentosReceber(contaId));
	}

	@PostMapping(RECEBER)
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('FINANCEIRO_PAGAMENTO_REGISTRAR')")
	@Operation(summary = "Registra um recebimento da conta a receber",
			description = "Parcial ou total, até o saldo (RN20); quitada, a conta passa a PAGA. Gera uma receita "
					+ "(RN19). Conta paga ou cancelada não recebe (RN21); data futura é recusada.")
	ResponseEntity<PagamentoResponse> registrarPagamentoNaContaReceber(@PathVariable UUID contaId,
			@Valid @RequestBody PagamentoRequest request) {
		DadosDoPagamento novo = registrar.registrarNaContaReceber(contaId, request.paraComando());
		return criado("/api/financeiro/contas-receber/" + contaId + "/pagamentos/" + novo.id(), novo);
	}

	@DeleteMapping(RECEBER + "/{pagamentoId}")
	@PreAuthorize("hasAuthority('FINANCEIRO_PAGAMENTO_REGISTRAR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Estorna um recebimento",
			description = "A receita dele sai junto; a conta paga volta a ABERTA.")
	void estornarPagamentoDaContaReceber(@PathVariable UUID contaId, @PathVariable UUID pagamentoId) {
		estornar.estornarDaContaReceber(contaId, pagamentoId);
	}

	// ----------------------------------------------------------- contas a pagar

	@GetMapping(PAGAR)
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	@Operation(summary = "Lista os pagamentos da conta a pagar", description = "Do mais antigo para o mais recente.")
	List<PagamentoResponse> listarPagamentosDaContaPagar(@PathVariable UUID contaId) {
		return PagamentoResponse.de(consultar.pagamentosPagar(contaId));
	}

	@PostMapping(PAGAR)
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('FINANCEIRO_PAGAMENTO_REGISTRAR')")
	@Operation(summary = "Registra um pagamento da conta a pagar",
			description = "Parcial ou total, até o saldo (RN20); quitada, a conta passa a PAGA. Gera uma despesa "
					+ "(RN19). Conta paga ou cancelada não recebe pagamento (RN21); data futura é recusada.")
	ResponseEntity<PagamentoResponse> registrarPagamentoNaContaPagar(@PathVariable UUID contaId,
			@Valid @RequestBody PagamentoRequest request) {
		DadosDoPagamento novo = registrar.registrarNaContaPagar(contaId, request.paraComando());
		return criado("/api/financeiro/contas-pagar/" + contaId + "/pagamentos/" + novo.id(), novo);
	}

	@DeleteMapping(PAGAR + "/{pagamentoId}")
	@PreAuthorize("hasAuthority('FINANCEIRO_PAGAMENTO_REGISTRAR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Estorna um pagamento", description = "A despesa dele sai junto; a conta paga volta a ABERTA.")
	void estornarPagamentoDaContaPagar(@PathVariable UUID contaId, @PathVariable UUID pagamentoId) {
		estornar.estornarDaContaPagar(contaId, pagamentoId);
	}

	private static ResponseEntity<PagamentoResponse> criado(String local, DadosDoPagamento pagamento) {
		return ResponseEntity.created(URI.create(local)).body(PagamentoResponse.de(pagamento));
	}

}
