package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um contrato sem honorários foi excluído (HU31). */
public record ContratoExcluidoEvent(UUID tenantId, UUID contratoId, DadosContrato dados, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
