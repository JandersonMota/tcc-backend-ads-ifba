package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma parte saiu do processo (HU15), com os dados que tinha, para saber qual saiu. */
public record ProcessoParteRemovidaEvent(UUID tenantId, UUID processoId, UUID parteId, DadosParte dados,
		UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
