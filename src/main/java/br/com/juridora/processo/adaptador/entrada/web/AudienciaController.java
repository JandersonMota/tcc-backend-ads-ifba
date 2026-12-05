package br.com.juridora.processo.adaptador.entrada.web;

import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.processo.aplicacao.casodeuso.AudienciasDoProcessoCasoDeUso;
import br.com.juridora.processo.aplicacao.consulta.ConsultarCompromissosCasoDeUso;
import br.com.juridora.processo.aplicacao.consulta.DadosDaAudiencia;
import br.com.juridora.processo.dominio.modelo.AcaoDaAudiencia;
import br.com.juridora.processo.dominio.modelo.StatusAudiencia;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Audiências do processo (HU27, RF17). Ler exige {@code PROCESSO_VISUALIZAR}; mudar,
 * {@code PROCESSO_EDITAR}. O escritório vem do token; processo de outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/processos/{id}/audiencias")
@Tag(name = "Audiências do processo", description = "Audiências com tipo, data e hora, local, responsável e status")
class AudienciaController {

	private final ConsultarCompromissosCasoDeUso consultar;

	private final AudienciasDoProcessoCasoDeUso audiencias;

	AudienciaController(ConsultarCompromissosCasoDeUso consultar, AudienciasDoProcessoCasoDeUso audiencias) {
		this.consultar = consultar;
		this.audiencias = audiencias;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('PROCESSO_VISUALIZAR')")
	@Operation(summary = "Audiências do processo",
			description = "Em ordem de data e hora; `status` filtra (vários valores).")
	List<AudienciaResponse> listar(@PathVariable UUID id,
			@RequestParam(required = false) Set<StatusAudiencia> status) {
		return consultar.audiencias(id, status).stream().map(AudienciaResponse::de).toList();
	}

	@GetMapping("/{audienciaId}")
	@PreAuthorize("hasAuthority('PROCESSO_VISUALIZAR')")
	AudienciaResponse buscar(@PathVariable UUID id, @PathVariable UUID audienciaId) {
		return AudienciaResponse.de(consultar.audiencia(id, audienciaId));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Agenda uma audiência", description = "Só em processo ativo; nasce AGENDADA.")
	ResponseEntity<AudienciaResponse> agendar(@PathVariable UUID id, @Valid @RequestBody AudienciaRequest request) {
		DadosDaAudiencia nova = audiencias.agendar(id, request.paraComando());
		return ResponseEntity.created(URI.create("/api/processos/" + id + "/audiencias/" + nova.id()))
				.body(AudienciaResponse.de(nova));
	}

	@PutMapping("/{audienciaId}")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@Operation(summary = "Substitui os dados de uma audiência agendada",
			description = "Redesignar é mudar a data e hora. Só em processo ativo.")
	AudienciaResponse alterar(@PathVariable UUID id, @PathVariable UUID audienciaId,
			@Valid @RequestBody AudienciaRequest request) {
		return AudienciaResponse.de(audiencias.alterar(id, audienciaId, request.paraComando()));
	}

	@PostMapping("/{audienciaId}/realizar")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@Operation(summary = "AGENDADA → REALIZADA", description = "Só depois da data e hora da audiência.")
	AudienciaResponse realizar(@PathVariable UUID id, @PathVariable UUID audienciaId) {
		return AudienciaResponse.de(audiencias.mudarStatus(id, audienciaId, AcaoDaAudiencia.REALIZAR));
	}

	@PostMapping("/{audienciaId}/cancelar")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@Operation(summary = "AGENDADA → CANCELADA")
	AudienciaResponse cancelar(@PathVariable UUID id, @PathVariable UUID audienciaId) {
		return AudienciaResponse.de(audiencias.mudarStatus(id, audienciaId, AcaoDaAudiencia.CANCELAR));
	}

	@PostMapping("/{audienciaId}/reabrir")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@Operation(summary = "REALIZADA ou CANCELADA → AGENDADA", description = "Só em processo ativo.")
	AudienciaResponse reabrir(@PathVariable UUID id, @PathVariable UUID audienciaId) {
		return AudienciaResponse.de(audiencias.mudarStatus(id, audienciaId, AcaoDaAudiencia.REABRIR));
	}

	@DeleteMapping("/{audienciaId}")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void remover(@PathVariable UUID id, @PathVariable UUID audienciaId) {
		audiencias.remover(id, audienciaId);
	}

}
