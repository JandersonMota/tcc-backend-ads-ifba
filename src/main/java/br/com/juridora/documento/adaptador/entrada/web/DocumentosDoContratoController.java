package br.com.juridora.documento.adaptador.entrada.web;

import java.util.UUID;

import br.com.juridora.documento.dominio.TipoVinculo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.core.io.InputStreamResource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Documentos do contrato (HU33, RF36). Ver e baixar exigem {@code FINANCEIRO_VISUALIZAR};
 * anexar e excluir, {@code FINANCEIRO_EDITAR} (a permissão do dono, decisão do autor
 * em 03/12/2026). Contrato de outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/financeiro/contratos/{id}/documentos")
@Tag(name = "Documentos", description = "Arquivos anexados a clientes, processos, atividades e contratos")
class DocumentosDoContratoController {

	private static final TipoVinculo VINCULO = TipoVinculo.CONTRATO;

	private final RotasDeDocumentos rotas;

	DocumentosDoContratoController(RotasDeDocumentos rotas) {
		this.rotas = rotas;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	@Operation(summary = "Lista os documentos do contrato",
			description = "Do mais recente para o mais antigo; sort é ignorado.")
	PagedModel<DocumentoResponse> listar(@PathVariable UUID id,
			@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		return rotas.listar(VINCULO, id, pagina);
	}

	@GetMapping("/{documentoId}")
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	DocumentoResponse buscar(@PathVariable UUID id, @PathVariable UUID documentoId) {
		return rotas.buscar(VINCULO, id, documentoId);
	}

	@GetMapping("/{documentoId}/conteudo")
	@PreAuthorize("hasAuthority('FINANCEIRO_VISUALIZAR')")
	@Operation(summary = "Baixa o arquivo", description = "Sempre como anexo, com o nome e o tipo gravados.")
	ResponseEntity<InputStreamResource> baixar(@PathVariable UUID id, @PathVariable UUID documentoId) {
		return rotas.baixar(VINCULO, id, documentoId);
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@Operation(summary = "Anexa um arquivo",
			description = "Multipart com o arquivo em 'arquivo' (até 25 MB, tipos aceitos) e 'descricao' opcional.")
	ResponseEntity<DocumentoResponse> anexar(@PathVariable UUID id, @RequestPart("arquivo") MultipartFile arquivo,
			@RequestParam(required = false) String descricao) {
		return rotas.anexar(VINCULO, id, arquivo, descricao, "/api/financeiro/contratos/" + id);
	}

	@DeleteMapping("/{documentoId}")
	@PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void excluir(@PathVariable UUID id, @PathVariable UUID documentoId) {
		rotas.excluir(VINCULO, id, documentoId);
	}

}
