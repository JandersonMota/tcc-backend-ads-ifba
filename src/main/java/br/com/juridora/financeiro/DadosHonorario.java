package br.com.juridora.financeiro;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dados de um honorário nos eventos do módulo (HU22), como o consumidor precisa para registrar o
 * antes e o depois (auditoria, HU12). Tudo em texto: IDs, tipo ({@code FIXO}, {@code PARCELADO},
 * {@code POR_ETAPA}) e valor com duas casas ({@code 1500.00}). O contrato (HU31) é opcional.
 */
public record DadosHonorario(String clienteId, String processoId, String tipo, String valor, String descricao,
		String contratoId) {

	/** Campo → valor, incluindo os nulos. */
	public Map<String, Object> campos() {
		Map<String, Object> campos = new LinkedHashMap<>();
		campos.put("clienteId", clienteId);
		campos.put("processoId", processoId);
		campos.put("tipo", tipo);
		campos.put("valor", valor);
		campos.put("descricao", descricao);
		campos.put("contratoId", contratoId);
		return campos;
	}

}
