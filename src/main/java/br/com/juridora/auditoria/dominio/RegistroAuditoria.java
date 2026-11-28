package br.com.juridora.auditoria.dominio;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Registro de auditoria gravado, como é consultado (HU12). Nunca é alterado nem excluído (RN23). */
public record RegistroAuditoria(UUID id, UUID usuarioId, AcaoAuditoria acao, EntidadeAuditada entidade,
		UUID entidadeId, Instant ocorridoEm, Map<String, Object> antes, Map<String, Object> depois) {
}
