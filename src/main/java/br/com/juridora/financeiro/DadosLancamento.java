package br.com.juridora.financeiro;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dados de uma receita ou despesa avulsa nos eventos do módulo (HU25), como o consumidor precisa
 * para registrar o antes e o depois (auditoria). Tudo em texto: valor com duas casas
 * ({@code 1500.00}) e data ISO ({@code 2026-12-01}); categoria e centro de custo opcionais (HU31).
 */
public record DadosLancamento(String descricao, String valor, String data, String categoriaId, String centroCustoId) {

	/** Campo → valor. */
	public Map<String, Object> campos() {
		Map<String, Object> campos = new LinkedHashMap<>();
		campos.put("descricao", descricao);
		campos.put("valor", valor);
		campos.put("data", data);
		campos.put("categoriaId", categoriaId);
		campos.put("centroCustoId", centroCustoId);
		return campos;
	}

}
