package br.com.juridora.financeiro;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dados de um contrato nos eventos do módulo (HU31), como o consumidor precisa para registrar o
 * antes e o depois (auditoria, HU12). Tudo em texto: IDs, valor com duas casas ({@code 1500.00}),
 * datas ISO ({@code 2026-12-03}) e status ({@code VIGENTE}, {@code ENCERRADO}, {@code CANCELADO}).
 */
public record DadosContrato(String clienteId, String processoId, String objeto, String valor, String inicio,
		String fim, String status) {

	/** Campo → valor, incluindo os nulos. */
	public Map<String, Object> campos() {
		Map<String, Object> campos = new LinkedHashMap<>();
		campos.put("clienteId", clienteId);
		campos.put("processoId", processoId);
		campos.put("objeto", objeto);
		campos.put("valor", valor);
		campos.put("inicio", inicio);
		campos.put("fim", fim);
		campos.put("status", status);
		return campos;
	}

}
