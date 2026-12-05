package br.com.juridora.auditoria.adaptador.entrada.web;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import br.com.juridora.auditoria.dominio.RegistroAuditoria;
import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

/**
 * Um registro de auditoria (RN24): quem ({@code usuarioId}, nulo só no cadastro público do
 * escritório), quando, o quê e os valores antes e depois.
 */
record RegistroAuditoriaResponse(
		UUID id,
		@Nullable UUID usuarioId,
		@Schema(example = "GRUPO_RENOMEADO") String acao,
		@Schema(example = "GRUPO") String entidade,
		UUID entidadeId,
		Instant ocorridoEm,
		@Schema(example = "{\"nome\": \"Financeiro\"}") @Nullable Map<String, Object> antes,
		@Schema(example = "{\"nome\": \"Contas\"}") @Nullable Map<String, Object> depois) {

	static RegistroAuditoriaResponse de(RegistroAuditoria registro) {
		return new RegistroAuditoriaResponse(registro.id(), registro.usuarioId(), registro.acao().name(),
				registro.entidade().name(), registro.entidadeId(), registro.ocorridoEm(), registro.antes(),
				registro.depois());
	}

}
