package br.com.juridora.atividade;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dados de uma atividade nos eventos do módulo (HU18), como o consumidor precisa para registrar o
 * antes e o depois (auditoria, HU12). Tudo em texto: prioridade ({@code ALTA}, {@code MEDIA},
 * {@code BAIXA}), prazo ISO ({@code 2026-12-05}) e IDs; os opcionais são {@code null} quando vazios.
 */
public record DadosAtividade(String titulo, String descricao, String tipo, String prioridade, String prazo,
		String clienteId, String processoId) {

	/** Campo → valor, incluindo os nulos. */
	public Map<String, Object> campos() {
		Map<String, Object> campos = new LinkedHashMap<>();
		campos.put("titulo", titulo);
		campos.put("descricao", descricao);
		campos.put("tipo", tipo);
		campos.put("prioridade", prioridade);
		campos.put("prazo", prazo);
		campos.put("clienteId", clienteId);
		campos.put("processoId", processoId);
		return campos;
	}

}
