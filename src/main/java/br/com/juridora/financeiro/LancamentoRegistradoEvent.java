package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma receita ou despesa avulsa foi registrada (HU25). As geradas por pagamento vêm no {@link PagamentoRegistradoEvent}. */
public record LancamentoRegistradoEvent(UUID tenantId, UUID lancamentoId, TipoLancamento tipo, DadosLancamento dados,
		UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
