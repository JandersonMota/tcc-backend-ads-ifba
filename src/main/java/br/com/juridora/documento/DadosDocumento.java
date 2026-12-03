package br.com.juridora.documento;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dados de um documento nos eventos do módulo (HU33), como a auditoria precisa para registrar o
 * que entrou e o que saiu. Tudo em texto: vínculo ({@code CLIENTE}, {@code PROCESSO},
 * {@code ATIVIDADE}, {@code CONTRATO}), IDs, tamanho em bytes e o SHA-256 em hexadecimal.
 */
public record DadosDocumento(String vinculo, String vinculoId, String nomeArquivo, String tipoConteudo,
		String tamanho, String sha256, String descricao) {

	/** Campo → valor, incluindo os nulos. */
	public Map<String, Object> campos() {
		Map<String, Object> campos = new LinkedHashMap<>();
		campos.put("vinculo", vinculo);
		campos.put("vinculoId", vinculoId);
		campos.put("nomeArquivo", nomeArquivo);
		campos.put("tipoConteudo", tipoConteudo);
		campos.put("tamanho", tamanho);
		campos.put("sha256", sha256);
		campos.put("descricao", descricao);
		return campos;
	}

}
