package br.com.juridora.processo;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dados de uma movimentação nos eventos do módulo (HU16), como o consumidor precisa para registrar
 * o antes e o depois (auditoria, HU12). Tudo em texto: data ISO ({@code 2026-08-20}) e origem
 * ({@code MANUAL}).
 */
public record DadosMovimentacao(String data, String descricao, String origem) {

	/** Campo → valor. */
	public Map<String, Object> campos() {
		Map<String, Object> campos = new LinkedHashMap<>();
		campos.put("data", data);
		campos.put("descricao", descricao);
		campos.put("origem", origem);
		return campos;
	}

}
