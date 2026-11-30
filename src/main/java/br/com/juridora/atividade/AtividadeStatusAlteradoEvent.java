package br.com.juridora.atividade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * O status de uma atividade mudou (HU20, RF20); só é publicado quando mudou de fato.
 *
 * @param acao     o verbo da ação ({@code iniciar}, {@code concluir}, {@code reabrir}, {@code retomar},
 *                 {@code bloquear}, {@code desbloquear}, {@code cancelar})
 * @param anterior status antes ({@code A_FAZER}, {@code EM_ANDAMENTO}...)
 * @param atual    status depois
 */
public record AtividadeStatusAlteradoEvent(UUID tenantId, UUID atividadeId, String acao, String anterior,
		String atual, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
