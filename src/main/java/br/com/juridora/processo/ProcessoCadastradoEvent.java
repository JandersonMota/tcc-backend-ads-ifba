package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um processo foi cadastrado, já ativo (HU14). */
public record ProcessoCadastradoEvent(UUID tenantId, UUID processoId, DadosCadastraisProcesso dados,
		UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
