package br.com.juridora.atividade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Os dados de uma atividade mudaram (HU18); só é publicado quando algo mudou de fato. */
public record AtividadeAlteradaEvent(UUID tenantId, UUID atividadeId, DadosAtividade anteriores,
		DadosAtividade atuais, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
