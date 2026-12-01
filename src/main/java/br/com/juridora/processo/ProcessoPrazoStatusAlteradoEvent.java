package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um prazo foi cumprido, cancelado ou reaberto (HU27); só é publicado quando o status mudou. */
public record ProcessoPrazoStatusAlteradoEvent(UUID tenantId, UUID processoId, UUID prazoId, String statusAnterior, String statusAtual, UUID executadoPor, Instant ocorridoEm)
		implements EventoDominio {
}
