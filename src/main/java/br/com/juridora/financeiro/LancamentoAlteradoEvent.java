package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Os dados de uma receita ou despesa avulsa mudaram (HU25); só é publicado quando algo mudou de fato. */
public record LancamentoAlteradoEvent(UUID tenantId, UUID lancamentoId, TipoLancamento tipo,
		DadosLancamento anteriores, DadosLancamento atuais, UUID executadoPor, Instant ocorridoEm)
		implements EventoDominio {
}
