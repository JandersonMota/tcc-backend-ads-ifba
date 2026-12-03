package br.com.juridora.documento.adaptador.entrada.web;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import br.com.juridora.documento.aplicacao.ArquivoEnviado;
import br.com.juridora.documento.aplicacao.ConteudoDoDocumento;
import br.com.juridora.documento.aplicacao.DadosDoDocumento;
import br.com.juridora.documento.aplicacao.DocumentosServico;
import br.com.juridora.documento.dominio.TipoVinculo;
import org.springframework.core.io.InputStreamResource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * O que as rotas de documentos fazem, igual para os quatro donos (HU33); cada controller só define
 * o caminho e as permissões do dono.
 */
@Component
class RotasDeDocumentos {

	private final DocumentosServico documentos;

	RotasDeDocumentos(DocumentosServico documentos) {
		this.documentos = documentos;
	}

	PagedModel<DocumentoResponse> listar(TipoVinculo vinculo, UUID id, Pageable pagina) {
		return new PagedModel<>(documentos.listar(vinculo, id, pagina).map(DocumentoResponse::de));
	}

	DocumentoResponse buscar(TipoVinculo vinculo, UUID id, UUID documentoId) {
		return DocumentoResponse.de(documentos.buscar(vinculo, id, documentoId));
	}

	ResponseEntity<DocumentoResponse> anexar(TipoVinculo vinculo, UUID id, MultipartFile arquivo, String descricao,
			String caminhoDoDono) {
		DadosDoDocumento novo = documentos.anexar(vinculo, id, new ArquivoDoMultipart(arquivo), descricao);
		return ResponseEntity.created(URI.create(caminhoDoDono + "/documentos/" + novo.id()))
				.body(DocumentoResponse.de(novo));
	}

	/**
	 * Sempre como anexo ({@code Content-Disposition: attachment}), com o tipo gravado no anexo e
	 * {@code nosniff} (Spring Security): o navegador não abre nem interpreta o arquivo na página da API.
	 */
	ResponseEntity<InputStreamResource> baixar(TipoVinculo vinculo, UUID id, UUID documentoId) {
		ConteudoDoDocumento conteudo = documentos.baixar(vinculo, id, documentoId);
		DadosDoDocumento dados = conteudo.dados();
		ContentDisposition anexo = ContentDisposition.attachment()
				.filename(dados.nomeArquivo(), StandardCharsets.UTF_8)
				.build();
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(dados.tipoConteudo()))
				.contentLength(dados.tamanho())
				.header(HttpHeaders.CONTENT_DISPOSITION, anexo.toString())
				.eTag("\"" + dados.sha256() + "\"")
				.cacheControl(CacheControl.noStore())
				.body(new InputStreamResource(conteudo.conteudo()));
	}

	void excluir(TipoVinculo vinculo, UUID id, UUID documentoId) {
		documentos.excluir(vinculo, id, documentoId);
	}

	private record ArquivoDoMultipart(MultipartFile arquivo) implements ArquivoEnviado {

		@Override
		public String nome() {
			return arquivo.getOriginalFilename();
		}

		@Override
		public long tamanho() {
			return arquivo.getSize();
		}

		@Override
		public InputStream abrir() throws IOException {
			return arquivo.getInputStream();
		}

	}

}
