package br.com.juridora.portabilidade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * O arquivo de um backup ou de uma exportação foi baixado (HU35): os dados saíram do sistema, e a
 * auditoria registra quem e quando (LGPD).
 *
 * @param tipo {@code BACKUP} ou {@code EXPORTACAO}
 */
public record ArquivoDePortabilidadeBaixadoEvent(UUID tenantId, UUID solicitacaoId, String tipo,
		UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
