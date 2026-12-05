package br.com.juridora.portabilidade.adaptador.entrada.web;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import br.com.juridora.portabilidade.aplicacao.ArquivoDaSolicitacao;
import br.com.juridora.portabilidade.aplicacao.DadosDaSolicitacao;
import br.com.juridora.portabilidade.aplicacao.PortabilidadeServico;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.core.io.InputStreamResource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
 * Backup e exportação dos dados do escritório (HU35, RF38, RF39), só para o proprietário (RN04):
 * os dados saem do sistema. O pedido responde 202 com a solicitação {@code PENDENTE}; o arquivo
 * ZIP é gerado em segundo plano e baixado em {@code /solicitacoes/{id}/arquivo} por 7 dias.
 */
@RestController
@RequestMapping("/api/portabilidade")
@Tag(name = "Portabilidade", description = "Backup e exportação dos dados do escritório")
class PortabilidadeController {

	private static final String SOLICITACOES = "/api/portabilidade/solicitacoes/";

	private final PortabilidadeServico portabilidade;

	PortabilidadeController(PortabilidadeServico portabilidade) {
		this.portabilidade = portabilidade;
	}

	@PostMapping("/backups")
	@ResponseStatus(HttpStatus.ACCEPTED)
	@PreAuthorize("hasRole('PROPRIETARIO')")
	@Operation(summary = "Pede o backup completo do escritório",
			description = "Todos os dados em JSON, com os arquivos dos documentos e um manifesto com o SHA-256 de "
					+ "cada arquivo. 409 se já houver um backup ou exportação sendo gerado.")
	ResponseEntity<SolicitacaoResponse> solicitarBackup() {
		return aceita(portabilidade.solicitarBackup());
	}

	@PostMapping("/exportacoes")
	@ResponseStatus(HttpStatus.ACCEPTED)
	@PreAuthorize("hasRole('PROPRIETARIO')")
	@Operation(summary = "Pede a exportação dos conjuntos de dados escolhidos",
			description = "Em CSV (planilha em português) ou JSON, num ZIP. 409 se já houver um backup ou "
					+ "exportação sendo gerado.")
	ResponseEntity<SolicitacaoResponse> solicitarExportacao(@Valid @RequestBody ExportacaoRequest requisicao) {
		return aceita(portabilidade.solicitarExportacao(requisicao.conjuntos(), requisicao.formato()));
	}

	@GetMapping("/solicitacoes")
	@PreAuthorize("hasRole('PROPRIETARIO')")
	@Operation(summary = "Lista os backups e as exportações pedidos",
			description = "Do mais recente para o mais antigo; sort é ignorado.")
	PagedModel<SolicitacaoResponse> listar(@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		return new PagedModel<>(portabilidade.listar(pagina).map(SolicitacaoResponse::de));
	}

	@GetMapping("/solicitacoes/{id}")
	@PreAuthorize("hasRole('PROPRIETARIO')")
	@Operation(summary = "Situação de um backup ou exportação")
	SolicitacaoResponse buscar(@PathVariable UUID id) {
		return SolicitacaoResponse.de(portabilidade.buscar(id));
	}

	/**
	 * O ZIP sempre como anexo, com o SHA-256 no {@code ETag} e sem cache: são todos os dados do
	 * escritório. 409 se ainda não estiver pronto ou tiver falhado; 410 depois de 7 dias.
	 */
	@GetMapping("/solicitacoes/{id}/arquivo")
	@PreAuthorize("hasRole('PROPRIETARIO')")
	@Operation(summary = "Baixa o arquivo ZIP do backup ou da exportação",
			description = "409 se ainda não estiver pronto ou tiver falhado; 410 depois de expirar (7 dias).")
	ResponseEntity<InputStreamResource> baixar(@PathVariable UUID id) {
		ArquivoDaSolicitacao arquivo = portabilidade.baixar(id);
		ContentDisposition anexo = ContentDisposition.attachment()
				.filename(arquivo.nome(), StandardCharsets.UTF_8)
				.build();
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType("application/zip"))
				.contentLength(arquivo.dados().tamanho())
				.header(HttpHeaders.CONTENT_DISPOSITION, anexo.toString())
				.eTag("\"" + arquivo.dados().sha256() + "\"")
				.cacheControl(CacheControl.noStore())
				.body(new InputStreamResource(arquivo.conteudo()));
	}

	private static ResponseEntity<SolicitacaoResponse> aceita(DadosDaSolicitacao solicitacao) {
		return ResponseEntity.accepted()
				.location(URI.create(SOLICITACOES + solicitacao.id()))
				.body(SolicitacaoResponse.de(solicitacao));
	}

}
