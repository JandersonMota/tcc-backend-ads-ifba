package br.com.juridora.processo;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dados de uma audiência nos eventos do módulo (HU27), como o consumidor precisa para registrar o
 * antes e o depois (auditoria, HU12). Tudo em texto: tipo, data e hora ISO em UTC
 * ({@code 2026-08-20T13:00:00Z}), local e observações (podem ser {@code null}), responsável pelo
 * ID e status ({@code AGENDADA}, {@code REALIZADA}, {@code CANCELADA}).
 */
public record DadosAudiencia(String tipo, String dataHora, String local, String responsavelId,
		String observacoes, String status) {

	/** Campo → valor, incluindo os nulos. */
	public Map<String, Object> campos() {
		Map<String, Object> campos = new LinkedHashMap<>();
		campos.put("tipo", tipo);
		campos.put("dataHora", dataHora);
		campos.put("local", local);
		campos.put("responsavelId", responsavelId);
		campos.put("observacoes", observacoes);
		campos.put("status", status);
		return campos;
	}

}
