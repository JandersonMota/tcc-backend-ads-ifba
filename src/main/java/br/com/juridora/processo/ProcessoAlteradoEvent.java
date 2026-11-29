package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Os dados de um processo mudaram (HU14); só é publicado quando algo mudou de fato. */
public record ProcessoAlteradoEvent(UUID tenantId, UUID processoId, DadosCadastraisProcesso anteriores,
		DadosCadastraisProcesso atuais, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
