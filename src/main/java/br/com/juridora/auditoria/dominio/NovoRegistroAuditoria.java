package br.com.juridora.auditoria.dominio;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Registro a gravar (RN24): quem ({@code usuarioId}), quando, o quê ({@code acao} sobre a
 * entidade) e os valores antes e depois. O escritório vem do tenant da execução.
 * <p>
 * {@code usuarioId} só é nulo no cadastro público do escritório, que acontece antes de existir
 * usuário. {@code antes} é vazio na criação e {@code depois} é vazio na exclusão.
 */
public record NovoRegistroAuditoria(UUID usuarioId, AcaoAuditoria acao, UUID entidadeId, Instant ocorridoEm,
		Map<String, Object> antes, Map<String, Object> depois) {

	public NovoRegistroAuditoria {
		Objects.requireNonNull(acao, "acao é obrigatória");
		Objects.requireNonNull(entidadeId, "entidadeId é obrigatório");
		Objects.requireNonNull(ocorridoEm, "ocorridoEm é obrigatório");
		antes = copia(antes);
		depois = copia(depois);
	}

	public EntidadeAuditada entidade() {
		return acao.entidade();
	}

	/** Mantém a ordem dos campos e aceita valores nulos (ex.: grupo anterior ausente). */
	private static Map<String, Object> copia(Map<String, Object> dados) {
		return dados == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(dados));
	}

}
