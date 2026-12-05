package br.com.juridora.financeiro.adaptador.entrada.web;

import java.net.URI;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.casodeuso.ParcelamentosCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.ConsultarParcelamentosCasoDeUso;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaPagar;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaReceber;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoParcelamento;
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
 * Parcelamentos de contas a receber e a pagar (HU31, RF35). Ler exige {@code FINANCEIRO_VISUALIZAR};
 * parcelar, {@code FINANCEIRO_CRIAR}; excluir, {@code FINANCEIRO_EXCLUIR}. Cada parcela é uma conta
 * comum, editada, cancelada e paga pelas rotas das contas. O escritório vem do token; parcelamento de
 * outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/financeiro")
@Tag(name = "Financeiro", description = "Financeiro do escritório: honorários, contas, pagamentos, receitas e despesas")
class ParcelamentoController {

	private static final String RECEBER = "/contas-receber/parcelamentos";

	private static final String PAGAR = "/contas-pagar/parcelamentos";

	private final ConsultarParcelamentosCasoDeUso consultar;

	private final ParcelamentosCasoDeUso parcelamentos;

	ParcelamentoController(ConsultarParcelamentosCasoDeUso consultar, ParcelamentosCasoDeUso parcelamentos) {
		this.consultar = consultar;
		this.parcelamentos = parcelamentos;
	}

	@PostMapping(RECEBER)
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('FINANCEIRO_CRIAR')")
	@Operation(summary = "Parcela uma conta a receber",
			description = "Divide o valor total em 2 a 120 contas abertas do cliente, com vencimento mensal a partir do "
					+ "primeiro (num mês mais curto, no último dia) e a diferença de centavos na primeira. Com honorário, "
					+ "as contas dele somam até o valor total do honorário. Categoria e centro de custo valem para todas.")
	ResponseEntity<ParcelamentoReceberResponse> parcelarReceber(
			@Valid @RequestBody ParcelamentoReceberRequest request) {
		DadosDoParcelamento<DadosDaContaReceber> novo = parcelamentos.parcelarReceber(request.paraComando());
		return ResponseEntity.created(URI.create("/api/financeiro" + RECEBER + "/" + novo.id()))
				.body(ParcelamentoReceberResponse.de(novo));
	}

	@GetMapping(RECEBER + "/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	ParcelamentoReceberResponse buscarParcelamentoReceber(@PathVariable UUID id) {
		return ParcelamentoReceberResponse.de(consultar.buscarReceber(id));
	}

	@DeleteMapping(RECEBER + "/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EXCLUIR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui o parcelamento de contas a receber",
			description = "Sai com todas as parcelas, inclusive as canceladas, se nenhuma tiver recebimento.")
	void excluirParcelamentoReceber(@PathVariable UUID id) {
		parcelamentos.excluirReceber(id);
	}

	@PostMapping(PAGAR)
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('FINANCEIRO_CRIAR')")
	@Operation(summary = "Parcela uma conta a pagar",
			description = "Divide o valor total em 2 a 120 contas abertas ao fornecedor, com vencimento mensal a partir "
					+ "do primeiro (num mês mais curto, no último dia) e a diferença de centavos na primeira. Categoria e "
					+ "centro de custo valem para todas.")
	ResponseEntity<ParcelamentoPagarResponse> parcelarPagar(@Valid @RequestBody ParcelamentoPagarRequest request) {
		DadosDoParcelamento<DadosDaContaPagar> novo = parcelamentos.parcelarPagar(request.paraComando());
		return ResponseEntity.created(URI.create("/api/financeiro" + PAGAR + "/" + novo.id()))
				.body(ParcelamentoPagarResponse.de(novo));
	}

	@GetMapping(PAGAR + "/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	ParcelamentoPagarResponse buscarParcelamentoPagar(@PathVariable UUID id) {
		return ParcelamentoPagarResponse.de(consultar.buscarPagar(id));
	}

	@DeleteMapping(PAGAR + "/{id}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EXCLUIR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui o parcelamento de contas a pagar",
			description = "Sai com todas as parcelas, inclusive as canceladas, se nenhuma tiver pagamento.")
	void excluirParcelamentoPagar(@PathVariable UUID id) {
		parcelamentos.excluirPagar(id);
	}

}
