package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma conta foi cancelada (HU23); não é publicado se ela já estava cancelada. */
public record ContaCanceladaEvent(UUID tenantId, UUID contaId, TipoConta tipo, DadosConta anteriores,
		DadosConta atuais, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
