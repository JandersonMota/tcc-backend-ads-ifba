package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Os dados de um prazo mudaram (HU27); só é publicado quando algo mudou de fato. */
public record ProcessoPrazoAlteradoEvent(UUID tenantId, UUID processoId, UUID prazoId, DadosPrazo anteriores, DadosPrazo atuais, UUID executadoPor, Instant ocorridoEm)
		implements EventoDominio {
}
