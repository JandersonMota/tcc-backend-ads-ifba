package br.com.juridora.atividade.adaptador.entrada.web;

import java.net.URI;
import java.util.UUID;

import br.com.juridora.atividade.aplicacao.casodeuso.ComentarAtividadeCasoDeUso;
import br.com.juridora.atividade.aplicacao.consulta.ConsultarComentariosCasoDeUso;
import br.com.juridora.atividade.aplicacao.consulta.DadosDoComentario;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Comentários da atividade (HU29, RF22). Ver e comentar exigem só {@code ATIVIDADE_VISUALIZAR}
 * (decisão do autor em 02/12/2026). O comentário é imutável: não há rota para editar nem excluir.
 * Atividade de outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/atividades/{id}/comentarios")
@Tag(name = "Atividades", description = "Atividades do escritório, ligadas ou não a cliente e processo")
class ComentarioController {

	private final ConsultarComentariosCasoDeUso consultar;

	private final ComentarAtividadeCasoDeUso comentar;

	ComentarioController(ConsultarComentariosCasoDeUso consultar, ComentarAtividadeCasoDeUso comentar) {
		this.consultar = consultar;
		this.comentar = comentar;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('ATIVIDADE_VISUALIZAR')")
	@Operation(summary = "Lista os comentários da atividade",
			description = "Do mais antigo para o mais recente; sort é ignorado.")
	PagedModel<ComentarioResponse> listar(@PathVariable UUID id,
			@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		return new PagedModel<>(consultar.listar(id, pagina).map(ComentarioResponse::de));
	}

	@GetMapping("/{comentarioId}")
	@PreAuthorize("hasAuthority('ATIVIDADE_VISUALIZAR')")
	ComentarioResponse buscar(@PathVariable UUID id, @PathVariable UUID comentarioId) {
		return ComentarioResponse.de(consultar.buscar(id, comentarioId));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('ATIVIDADE_VISUALIZAR')")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Comenta a atividade",
			description = "Em qualquer status, inclusive concluída ou cancelada. O comentário não é editado nem "
					+ "excluído; aparece no histórico da atividade.")
	ResponseEntity<ComentarioResponse> comentar(@PathVariable UUID id,
			@Valid @RequestBody ComentarioRequest request) {
		DadosDoComentario novo = comentar.comentar(id, request.texto());
		return ResponseEntity.created(URI.create("/api/atividades/" + id + "/comentarios/" + novo.id()))
				.body(ComentarioResponse.de(novo));
	}

}
