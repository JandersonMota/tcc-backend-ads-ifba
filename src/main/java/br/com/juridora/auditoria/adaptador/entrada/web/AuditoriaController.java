package br.com.juridora.auditoria.adaptador.entrada.web;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.auditoria.aplicacao.ConsultarAuditoriaServico;
import br.com.juridora.auditoria.dominio.AcaoAuditoria;
import br.com.juridora.auditoria.dominio.EntidadeAuditada;
import br.com.juridora.auditoria.dominio.FiltroAuditoria;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Consulta do registro de auditoria do escritório (HU12, RF10). Somente leitura: não há rota
 * para alterar ou excluir registros (RN23).
 */
@RestController
@RequestMapping("/api/auditoria")
@Tag(name = "Auditoria", description = "Quem alterou o quê no escritório, e quando")
class AuditoriaController {

	private final ConsultarAuditoriaServico consultar;

	AuditoriaController(ConsultarAuditoriaServico consultar) {
		this.consultar = consultar;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('AUDITORIA_VISUALIZAR')")
	@Operation(summary = "Consulta o registro de auditoria",
			description = "Do mais recente para o mais antigo. Filtros opcionais; o período (de, ate) é fechado "
					+ "nas duas pontas, em ISO-8601 (ex.: 2026-11-28T00:00:00Z).")
	PagedModel<RegistroAuditoriaResponse> consultar(
			@RequestParam(required = false) EntidadeAuditada entidade,
			@RequestParam(required = false) UUID entidadeId,
			@RequestParam(required = false) UUID usuario,
			@RequestParam(required = false) AcaoAuditoria acao,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant de,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant ate,
			@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		FiltroAuditoria filtro = new FiltroAuditoria(entidade, entidadeId, usuario, acao, de, ate);
		// A ordem é sempre do mais recente para o mais antigo; ordenação pedida é ignorada.
		Pageable semOrdenacao = PageRequest.of(pagina.getPageNumber(), pagina.getPageSize());
		return new PagedModel<>(consultar.consultar(filtro, semOrdenacao).map(RegistroAuditoriaResponse::de));
	}

}
