package br.com.juridora.atividade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma atividade foi excluída de vez (HU18); leva os dados que ela tinha. */
public record AtividadeExcluidaEvent(UUID tenantId, UUID atividadeId, DadosAtividade dados, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
