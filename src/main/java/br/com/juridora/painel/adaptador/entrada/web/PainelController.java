package br.com.juridora.painel.adaptador.entrada.web;

import java.time.LocalDate;

import br.com.juridora.painel.aplicacao.ConsultarPainelCasoDeUso;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Dashboard do escritório (HU26, RF24). Exige {@code DASHBOARD_VISUALIZAR}; o bloco financeiro só
 * vem com {@code FINANCEIRO_VISUALIZAR} (sem ela, {@code financeiro} é {@code null}).
 */
@RestController
@RequestMapping("/api/painel")
@Tag(name = "Painel", description = "Dashboard com os indicadores jurídicos e financeiros do escritório")
class PainelController {

	static final String FINANCEIRO_VISUALIZAR = "FINANCEIRO_VISUALIZAR";

	private final ConsultarPainelCasoDeUso consultar;

	PainelController(ConsultarPainelCasoDeUso consultar) {
		this.consultar = consultar;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('DASHBOARD_VISUALIZAR')")
	@Operation(summary = "Mostra o dashboard do escritório",
			description = "Clientes ativos, processos por status, atividades pendentes com os prazos vencidos e "
					+ "dos próximos 7 dias e as 5 primeiras atividades do usuário. Com FINANCEIRO_VISUALIZAR, "
					+ "também receitas, despesas e saldo do período (padrão: o mês atual), o que falta receber e "
					+ "pagar nas contas abertas (com o atrasado) e as 5 primeiras contas atrasadas ou vencendo "
					+ "nos próximos 7 dias.")
	PainelResponse consultar(
			@Parameter(description = "Início do período das receitas e despesas (padrão: primeiro dia do mês atual)")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataDe,
			@Parameter(description = "Fim do período (padrão: último dia do mês atual)")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataAte,
			Authentication autenticacao) {
		boolean comFinanceiro = autenticacao.getAuthorities().stream()
				.anyMatch(autoridade -> FINANCEIRO_VISUALIZAR.equals(autoridade.getAuthority()));
		return PainelResponse.de(consultar.consultar(dataDe, dataAte, comFinanceiro));
	}

}
