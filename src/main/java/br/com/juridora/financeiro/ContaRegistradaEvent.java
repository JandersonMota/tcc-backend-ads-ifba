package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma conta a receber ou a pagar foi registrada (HU23). */
public record ContaRegistradaEvent(UUID tenantId, UUID contaId, TipoConta tipo, DadosConta dados, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
