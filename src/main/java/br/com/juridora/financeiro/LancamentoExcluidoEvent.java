package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma receita ou despesa avulsa foi excluída de vez (HU25), com o que ela tinha. */
public record LancamentoExcluidoEvent(UUID tenantId, UUID lancamentoId, TipoLancamento tipo, DadosLancamento dados,
		UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
