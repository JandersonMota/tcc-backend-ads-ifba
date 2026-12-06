package br.com.juridora.processo.adaptador.entrada.web;

import java.net.URI;
import java.util.UUID;

import br.com.juridora.processo.aplicacao.casodeuso.AlterarMovimentacaoCasoDeUso;
import br.com.juridora.processo.aplicacao.casodeuso.RegistrarMovimentacaoCasoDeUso;
import br.com.juridora.processo.aplicacao.casodeuso.RemoverMovimentacaoCasoDeUso;
import br.com.juridora.processo.aplicacao.consulta.ConsultarMovimentacoesCasoDeUso;
import br.com.juridora.processo.aplicacao.consulta.DadosDaMovimentacao;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Movimentações do processo (HU16, RF15): a linha do tempo. Ler exige {@code PROCESSO_VISUALIZAR};
 * registrar, editar e remover, {@code PROCESSO_EDITAR} (Matriz de Permissões: processos incluem as
 * movimentações). O escritório vem do token; processo de outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/processos/{id}/movimentacoes")
@Tag(name = "Movimentações do processo", description = "Linha do tempo do processo, com andamentos manuais")
class MovimentacaoController {

	private final ConsultarMovimentacoesCasoDeUso consultar;

	private final RegistrarMovimentacaoCasoDeUso registrar;

	private final AlterarMovimentacaoCasoDeUso alterar;

	private final RemoverMovimentacaoCasoDeUso remover;

	MovimentacaoController(ConsultarMovimentacoesCasoDeUso consultar, RegistrarMovimentacaoCasoDeUso registrar,
			AlterarMovimentacaoCasoDeUso alterar, RemoverMovimentacaoCasoDeUso remover) {
		this.consultar = consultar;
		this.registrar = registrar;
		this.alterar = alterar;
		this.remover = remover;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('PROCESSO_VISUALIZAR')")
	@Operation(summary = "Linha do tempo do processo",
			description = "Da data mais recente para a mais antiga; na mesma data, da registrada por último "
					+ "para a primeira. Vale em qualquer status do processo. A ordenação é fixa (sort é ignorado).")
	PagedModel<MovimentacaoResponse> listar(@PathVariable UUID id,
			@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		return new PagedModel<>(consultar.listar(id, pagina).map(MovimentacaoResponse::de));
	}

	@GetMapping("/{movimentacaoId}")
	@PreAuthorize("hasAuthority('PROCESSO_VISUALIZAR')")
	MovimentacaoResponse buscar(@PathVariable UUID id, @PathVariable UUID movimentacaoId) {
		return MovimentacaoResponse.de(consultar.buscar(id, movimentacaoId));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Registra uma movimentação manual",
			description = "Só em processo ativo (senão 422). A data não pode estar no futuro nem antes do ano "
					+ "do número CNJ.")
	ResponseEntity<MovimentacaoResponse> registrar(@PathVariable UUID id,
			@Valid @RequestBody MovimentacaoRequest request) {
		DadosDaMovimentacao nova = registrar.registrar(id, request.paraComando());
		return ResponseEntity.created(URI.create("/api/processos/" + id + "/movimentacoes/" + nova.id()))
				.body(MovimentacaoResponse.de(nova));
	}

	@PutMapping("/{movimentacaoId}")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@Operation(summary = "Corrige a data e a descrição", description = "Só em processo ativo (senão 422).")
	MovimentacaoResponse alterar(@PathVariable UUID id, @PathVariable UUID movimentacaoId,
			@Valid @RequestBody MovimentacaoRequest request) {
		return MovimentacaoResponse.de(alterar.alterar(id, movimentacaoId, request.paraComando()));
	}

	@DeleteMapping("/{movimentacaoId}")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@Operation(summary = "Remove a movimentação de vez", description = "Só em processo ativo (senão 422).")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void remover(@PathVariable UUID id, @PathVariable UUID movimentacaoId) {
		remover.remover(id, movimentacaoId);
	}

}
