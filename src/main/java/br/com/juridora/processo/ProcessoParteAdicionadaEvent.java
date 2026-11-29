package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma parte entrou no processo (HU15). */
public record ProcessoParteAdicionadaEvent(UUID tenantId, UUID processoId, UUID parteId, DadosParte dados,
		UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
