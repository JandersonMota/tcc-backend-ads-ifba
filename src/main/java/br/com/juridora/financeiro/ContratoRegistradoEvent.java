package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um contrato foi registrado (HU31). */
public record ContratoRegistradoEvent(UUID tenantId, UUID contratoId, DadosContrato dados, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
