package br.com.juridora.financeiro;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dados de um pagamento nos eventos do módulo (HU24), como o consumidor precisa para a auditoria.
 * Tudo em texto: ID do pagamento, data ISO ({@code 2026-12-01}), valor com duas casas
 * ({@code 1500.00}), forma ({@code PIX}...) e o status gravado da conta depois do pagamento ou do
 * estorno ({@code ABERTA} ou {@code PAGA}).
 */
public record DadosPagamento(String pagamentoId, String data, String valor, String forma, String statusDaConta) {

	/** Campo → valor, incluindo os nulos. */
	public Map<String, Object> campos() {
		Map<String, Object> campos = new LinkedHashMap<>();
		campos.put("pagamentoId", pagamentoId);
		campos.put("data", data);
		campos.put("valor", valor);
		campos.put("forma", forma);
		campos.put("statusDaConta", statusDaConta);
		return campos;
	}

}
