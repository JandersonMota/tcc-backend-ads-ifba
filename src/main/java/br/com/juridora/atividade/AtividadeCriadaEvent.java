package br.com.juridora.atividade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma atividade foi criada (HU18), a fazer e sob a responsabilidade de quem a criou. */
public record AtividadeCriadaEvent(UUID tenantId, UUID atividadeId, DadosAtividade dados, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
