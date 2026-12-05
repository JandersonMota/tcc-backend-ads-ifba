package br.com.juridora.processo.adaptador.entrada.web;

import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.processo.aplicacao.casodeuso.PrazosDoProcessoCasoDeUso;
import br.com.juridora.processo.aplicacao.consulta.ConsultarCompromissosCasoDeUso;
import br.com.juridora.processo.aplicacao.consulta.DadosDoPrazo;
import br.com.juridora.processo.dominio.modelo.AcaoDoPrazo;
import br.com.juridora.processo.dominio.modelo.StatusPrazo;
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
 * Prazos do processo (HU27, RF16). Ler exige {@code PROCESSO_VISUALIZAR}; mudar,
 * {@code PROCESSO_EDITAR} (Matriz de Permissões: processos incluem prazos e audiências). O
 * escritório vem do token; processo de outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/processos/{id}/prazos")
@Tag(name = "Prazos do processo", description = "Prazos processuais com responsável, prioridade e status")
class PrazoController {

	private final ConsultarCompromissosCasoDeUso consultar;

	private final PrazosDoProcessoCasoDeUso prazos;

	PrazoController(ConsultarCompromissosCasoDeUso consultar, PrazosDoProcessoCasoDeUso prazos) {
		this.consultar = consultar;
		this.prazos = prazos;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('PROCESSO_VISUALIZAR')")
	@Operation(summary = "Prazos do processo",
			description = "Da data final mais próxima para a mais distante; `status` filtra (vários valores).")
	List<PrazoResponse> listar(@PathVariable UUID id, @RequestParam(required = false) Set<StatusPrazo> status) {
		return consultar.prazos(id, status).stream().map(PrazoResponse::de).toList();
	}

	@GetMapping("/{prazoId}")
	@PreAuthorize("hasAuthority('PROCESSO_VISUALIZAR')")
	PrazoResponse buscar(@PathVariable UUID id, @PathVariable UUID prazoId) {
		return PrazoResponse.de(consultar.prazo(id, prazoId));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Agenda um prazo", description = "Só em processo ativo; nasce PENDENTE.")
	ResponseEntity<PrazoResponse> registrar(@PathVariable UUID id, @Valid @RequestBody PrazoRequest request) {
		DadosDoPrazo novo = prazos.registrar(id, request.paraComando());
		return ResponseEntity.created(URI.create("/api/processos/" + id + "/prazos/" + novo.id()))
				.body(PrazoResponse.de(novo));
	}

	@PutMapping("/{prazoId}")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@Operation(summary = "Substitui os dados de um prazo pendente", description = "Só em processo ativo.")
	PrazoResponse alterar(@PathVariable UUID id, @PathVariable UUID prazoId,
			@Valid @RequestBody PrazoRequest request) {
		return PrazoResponse.de(prazos.alterar(id, prazoId, request.paraComando()));
	}

	@PostMapping("/{prazoId}/cumprir")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@Operation(summary = "PENDENTE → CUMPRIDO")
	PrazoResponse cumprir(@PathVariable UUID id, @PathVariable UUID prazoId) {
		return PrazoResponse.de(prazos.mudarStatus(id, prazoId, AcaoDoPrazo.CUMPRIR));
	}

	@PostMapping("/{prazoId}/cancelar")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@Operation(summary = "PENDENTE → CANCELADO")
	PrazoResponse cancelar(@PathVariable UUID id, @PathVariable UUID prazoId) {
		return PrazoResponse.de(prazos.mudarStatus(id, prazoId, AcaoDoPrazo.CANCELAR));
	}

	@PostMapping("/{prazoId}/reabrir")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@Operation(summary = "CUMPRIDO ou CANCELADO → PENDENTE", description = "Só em processo ativo.")
	PrazoResponse reabrir(@PathVariable UUID id, @PathVariable UUID prazoId) {
		return PrazoResponse.de(prazos.mudarStatus(id, prazoId, AcaoDoPrazo.REABRIR));
	}

	@DeleteMapping("/{prazoId}")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void remover(@PathVariable UUID id, @PathVariable UUID prazoId) {
		prazos.remover(id, prazoId);
	}

}
