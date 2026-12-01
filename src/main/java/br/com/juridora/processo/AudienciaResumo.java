package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

/**
 * Audiência como os outros módulos a veem (dashboard, HU27).
 *
 * @param numeroCnj número do processo formatado
 * @param tipo      {@code CONCILIACAO}, {@code INSTRUCAO}...
 */
public record AudienciaResumo(UUID id, UUID processoId, String numeroCnj, String tipo, Instant dataHora,
		String local) {
}
