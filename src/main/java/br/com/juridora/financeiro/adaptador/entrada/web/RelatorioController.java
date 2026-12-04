package br.com.juridora.financeiro.adaptador.entrada.web;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.financeiro.aplicacao.consulta.AgrupamentoDoFluxo;
import br.com.juridora.financeiro.aplicacao.consulta.ConsultarRelatoriosCasoDeUso;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Relatórios financeiros básicos (HU32, RF34), com {@code FINANCEIRO_VISUALIZAR}: fluxo de caixa
 * (realizado e previsto) e receitas e despesas por categoria e por centro de custo. Saem em JSON ou,
 * com {@code formato=csv} (ou {@code Accept: text/csv}), em CSV para planilha, como anexo.
 */
@RestController
@RequestMapping("/api/financeiro/relatorios")
@Tag(name = "Financeiro", description = "Financeiro do escritório: honorários, contas, pagamentos, receitas e despesas")
class RelatorioController {

	static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

	private final ConsultarRelatoriosCasoDeUso consultar;

	RelatorioController(ConsultarRelatoriosCasoDeUso consultar) {
		this.consultar = consultar;
	}

	@GetMapping("/fluxo-de-caixa")
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	@Operation(summary = "Fluxo de caixa do período",
			description = "Uma linha por dia ou por mês (agrupamento DIA, até 366 linhas, ou MES, padrão, até 60): "
					+ "receitas e despesas realizadas (avulsas e geradas por pagamento), o saldo e o saldo "
					+ "acumulado a partir do saldo de antes do período; o que falta receber e pagar das contas "
					+ "abertas que vencem na linha e o saldo projetado (acumulado mais o previsto, inclusive o "
					+ "que ficou em aberto de antes do período). Período padrão: o ano atual (por mês) ou o mês "
					+ "atual (por dia). formato=csv devolve o CSV.")
	@ApiResponse(responseCode = "200", description = "Relatório em JSON ou, com formato=csv, em CSV", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = FluxoDeCaixaResponse.class)),
			@Content(mediaType = "text/csv", schema = @Schema(type = "string", format = "binary")) })
	ResponseEntity<?> fluxoDeCaixa(
			@Parameter(description = "Início do período, inclusive")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataDe,
			@Parameter(description = "Fim do período, inclusive")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataAte,
			@Parameter(description = "DIA ou MES (padrão)") @RequestParam(required = false) AgrupamentoDoFluxo agrupamento,
			@Parameter(description = "json (padrão) ou csv") @RequestParam(required = false) String formato,
			@RequestHeader(value = HttpHeaders.ACCEPT, required = false) String aceita) {
		return responder(formato, aceita, () -> consultar.fluxoDeCaixa(dataDe, dataAte, agrupamento),
				FluxoDeCaixaResponse::de, RelatoriosCsv::fluxoDeCaixa,
				fluxo -> nome("fluxo-de-caixa", fluxo.dataDe(), fluxo.dataAte()));
	}

	@GetMapping("/por-categoria")
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	@Operation(summary = "Receitas e despesas por categoria",
			description = "Realizadas no período (padrão: o mês atual), com o total e o percentual de cada "
					+ "categoria no seu tipo, do maior valor para o menor; as sem categoria por último. "
					+ "formato=csv devolve o CSV.")
	@ApiResponse(responseCode = "200", description = "Relatório em JSON ou, com formato=csv, em CSV", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = RelatorioPorCategoriaResponse.class)),
			@Content(mediaType = "text/csv", schema = @Schema(type = "string", format = "binary")) })
	ResponseEntity<?> porCategoria(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataDe,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataAte,
			@Parameter(description = "json (padrão) ou csv") @RequestParam(required = false) String formato,
			@RequestHeader(value = HttpHeaders.ACCEPT, required = false) String aceita) {
		return responder(formato, aceita, () -> consultar.porCategoria(dataDe, dataAte),
				RelatorioPorCategoriaResponse::de, RelatoriosCsv::porCategoria,
				relatorio -> nome("por-categoria", relatorio.dataDe(), relatorio.dataAte()));
	}

	@GetMapping("/por-centro-custo")
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	@Operation(summary = "Receitas, despesas e resultado por centro de custo",
			description = "Realizados no período (padrão: o mês atual), por nome do centro; os sem centro de "
					+ "custo por último. formato=csv devolve o CSV.")
	@ApiResponse(responseCode = "200", description = "Relatório em JSON ou, com formato=csv, em CSV", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = RelatorioPorCentroCustoResponse.class)),
			@Content(mediaType = "text/csv", schema = @Schema(type = "string", format = "binary")) })
	ResponseEntity<?> porCentroCusto(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataDe,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataAte,
			@Parameter(description = "json (padrão) ou csv") @RequestParam(required = false) String formato,
			@RequestHeader(value = HttpHeaders.ACCEPT, required = false) String aceita) {
		return responder(formato, aceita, () -> consultar.porCentroCusto(dataDe, dataAte),
				RelatorioPorCentroCustoResponse::de, RelatoriosCsv::porCentroCusto,
				relatorio -> nome("por-centro-custo", relatorio.dataDe(), relatorio.dataAte()));
	}

	/** Confere o formato antes de consultar, para o erro de formato não esperar pela consulta. */
	private static <R> ResponseEntity<?> responder(String formato, String aceita, Supplier<R> consulta,
			Function<R, ?> json, Function<R, byte[]> csv, Function<R, String> arquivo) {
		boolean emCsv = emCsv(formato, aceita);
		R relatorio = consulta.get();
		if (!emCsv) {
			return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(json.apply(relatorio));
		}
		return ResponseEntity.ok()
				.contentType(CSV)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(arquivo.apply(relatorio)).build().toString())
				.body(csv.apply(relatorio));
	}

	private static boolean emCsv(String formato, String aceita) {
		if (formato == null || formato.isBlank()) {
			return aceita != null && aceita.toLowerCase(Locale.ROOT).contains("text/csv");
		}
		return switch (formato.strip().toLowerCase(Locale.ROOT)) {
			case "csv" -> true;
			case "json" -> false;
			default -> throw new ValidacaoException("O formato do relatório deve ser json ou csv.");
		};
	}

	private static String nome(String relatorio, LocalDate de, LocalDate ate) {
		return relatorio + "_" + de + "_" + ate + ".csv";
	}

}
