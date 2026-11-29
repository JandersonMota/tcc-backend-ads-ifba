package br.com.juridora.processo;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dados de um processo nos eventos do módulo (HU14), como o consumidor precisa para registrar o
 * antes e o depois (auditoria, HU12). Tudo em texto, como fica no registro: número CNJ formatado,
 * valor da causa com duas casas ({@code 1500.00}) e data em ISO ({@code 2026-03-10}); campos não
 * informados são {@code null}. O status tem evento próprio.
 */
public record DadosCadastraisProcesso(String numeroCnj, String tribunal, String comarca, String vara,
		String classe, String assunto, String valorCausa, String dataDistribuicao) {

	/** Campo → valor, na ordem do cadastro, incluindo os nulos. */
	public Map<String, Object> campos() {
		Map<String, Object> campos = new LinkedHashMap<>();
		campos.put("numeroCnj", numeroCnj);
		campos.put("tribunal", tribunal);
		campos.put("comarca", comarca);
		campos.put("vara", vara);
		campos.put("classe", classe);
		campos.put("assunto", assunto);
		campos.put("valorCausa", valorCausa);
		campos.put("dataDistribuicao", dataDistribuicao);
		return campos;
	}

}
