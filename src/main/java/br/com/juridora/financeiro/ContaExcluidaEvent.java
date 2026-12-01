package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma conta foi excluída de vez (HU23), com o que ela tinha. */
public record ContaExcluidaEvent(UUID tenantId, UUID contaId, TipoConta tipo, DadosConta dados, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
