package br.com.juridora.documento.aplicacao;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.documento.dominio.Documento;
import br.com.juridora.documento.dominio.TipoVinculo;

/** Metadados de um documento, como saem da aplicação (HU33). */
public record DadosDoDocumento(UUID id, TipoVinculo vinculo, UUID vinculoId, String nomeArquivo,
		String tipoConteudo, long tamanho, String sha256, String descricao, UUID anexadoPor, Instant anexadoEm) {

	static DadosDoDocumento de(Documento documento) {
		return new DadosDoDocumento(documento.getId(), documento.getVinculo(), documento.getVinculoId(),
				documento.getNomeArquivo(), documento.getTipoConteudo(), documento.getTamanho(),
				documento.getSha256(), documento.getDescricao(), documento.getCreatedBy(), documento.getCreatedAt());
	}

}
