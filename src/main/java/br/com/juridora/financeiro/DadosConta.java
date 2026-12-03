package br.com.juridora.financeiro;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dados de uma conta nos eventos do módulo (HU23), como o consumidor precisa para registrar o antes
 * e o depois (auditoria, HU12). Tudo em texto: IDs, valor com duas casas ({@code 1500.00}),
 * vencimento ISO ({@code 2026-12-10}) e o status gravado ({@code ABERTA}, {@code PAGA} ou
 * {@code CANCELADA}). Cliente e honorário só nas contas a receber; fornecedor só nas a pagar; categoria
 * e centro de custo opcionais (HU31); parcelamento e número da parcela só nas parcelas (HU31).
 */
public record DadosConta(String clienteId, String honorarioId, String fornecedor, String descricao, String valor,
		String vencimento, String status, String categoriaId, String centroCustoId, String parcelamentoId,
		Integer parcela) {

	/** Campo → valor, incluindo os nulos. */
	public Map<String, Object> campos() {
		Map<String, Object> campos = new LinkedHashMap<>();
		campos.put("clienteId", clienteId);
		campos.put("honorarioId", honorarioId);
		campos.put("fornecedor", fornecedor);
		campos.put("descricao", descricao);
		campos.put("valor", valor);
		campos.put("vencimento", vencimento);
		campos.put("status", status);
		campos.put("categoriaId", categoriaId);
		campos.put("centroCustoId", centroCustoId);
		campos.put("parcelamentoId", parcelamentoId);
		campos.put("parcela", parcela);
		return campos;
	}

}
