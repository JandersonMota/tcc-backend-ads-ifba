package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** O contrato foi encerrado, cancelado ou reaberto (HU31); não é publicado se o status já era o pedido. */
public record ContratoStatusAlteradoEvent(UUID tenantId, UUID contratoId, DadosContrato anteriores,
		DadosContrato atuais, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
