package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Os dados de uma conta mudaram (HU23); só é publicado quando algo mudou de fato. */
public record ContaAlteradaEvent(UUID tenantId, UUID contaId, TipoConta tipo, DadosConta anteriores,
		DadosConta atuais, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
