package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * Um processo foi excluído de vez e liberou a vaga no plano (HU14). Leva só o número CNJ
 * formatado, para saber qual saiu.
 */
public record ProcessoExcluidoEvent(UUID tenantId, UUID processoId, String numeroCnj, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
