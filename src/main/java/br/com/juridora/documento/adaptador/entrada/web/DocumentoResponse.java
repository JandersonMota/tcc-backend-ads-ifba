package br.com.juridora.documento.adaptador.entrada.web;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.documento.aplicacao.DadosDoDocumento;
import org.jspecify.annotations.Nullable;

/**
 * Metadados de um documento (HU33). O conteúdo sai pela rota {@code /conteudo}.
 *
 * @param tamanho em bytes
 * @param sha256  hash do conteúdo em hexadecimal, para conferir a integridade do arquivo baixado
 */
record DocumentoResponse(UUID id, String vinculo, UUID vinculoId, String nomeArquivo, String tipoConteudo,
		long tamanho, String sha256, @Nullable String descricao, @Nullable UUID anexadoPor, Instant anexadoEm) {

	static DocumentoResponse de(DadosDoDocumento dados) {
		return new DocumentoResponse(dados.id(), dados.vinculo().name(), dados.vinculoId(), dados.nomeArquivo(),
				dados.tipoConteudo(), dados.tamanho(), dados.sha256(), dados.descricao(), dados.anexadoPor(),
				dados.anexadoEm());
	}

}
