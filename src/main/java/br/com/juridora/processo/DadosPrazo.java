package br.com.juridora.processo;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dados de um prazo nos eventos do módulo (HU27), como o consumidor precisa para registrar o antes
 * e o depois (auditoria, HU12). Tudo em texto: datas ISO ({@code 2026-08-20}, a inicial pode ser
 * {@code null}), responsável pelo ID, prioridade ({@code BAIXA}, {@code MEDIA}, {@code ALTA}) e
 * status ({@code PENDENTE}, {@code CUMPRIDO}, {@code CANCELADO}).
 */
public record DadosPrazo(String descricao, String responsavelId, String dataInicio, String dataFim,
		String prioridade, String status) {

	/** Campo → valor, incluindo os nulos. */
	public Map<String, Object> campos() {
		Map<String, Object> campos = new LinkedHashMap<>();
		campos.put("descricao", descricao);
		campos.put("responsavelId", responsavelId);
		campos.put("dataInicio", dataInicio);
		campos.put("dataFim", dataFim);
		campos.put("prioridade", prioridade);
		campos.put("status", status);
		return campos;
	}

}
