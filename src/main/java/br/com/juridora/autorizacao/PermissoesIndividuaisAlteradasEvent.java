package br.com.juridora.autorizacao;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * As permissões individuais de um usuário mudaram (HU30); só é publicado quando algo mudou.
 * Consumido pela auditoria (entidade do usuário).
 */
public record PermissoesIndividuaisAlteradasEvent(UUID tenantId, UUID usuarioId, Set<String> concedidasAnteriores,
		Set<String> revogadasAnteriores, Set<String> concedidas, Set<String> revogadas, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {

	public PermissoesIndividuaisAlteradasEvent {
		concedidasAnteriores = Set.copyOf(concedidasAnteriores);
		revogadasAnteriores = Set.copyOf(revogadasAnteriores);
		concedidas = Set.copyOf(concedidas);
		revogadas = Set.copyOf(revogadas);
	}

}
