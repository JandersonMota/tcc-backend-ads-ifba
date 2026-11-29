package br.com.juridora.processo;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dados de uma parte nos eventos do módulo (HU15), como o consumidor precisa para registrar o
 * antes e o depois (auditoria, HU12). Tudo em texto: tipo de pessoa ({@code PF}, {@code PJ}),
 * documento sem pontuação ou {@code null}, polo ({@code ATIVO}, {@code PASSIVO}, {@code TERCEIRO}).
 */
public record DadosParte(String nome, String tipoPessoa, String documento, String polo) {

	/** Campo → valor, incluindo os nulos. */
	public Map<String, Object> campos() {
		Map<String, Object> campos = new LinkedHashMap<>();
		campos.put("nome", nome);
		campos.put("tipoPessoa", tipoPessoa);
		campos.put("documento", documento);
		campos.put("polo", polo);
		return campos;
	}

}
