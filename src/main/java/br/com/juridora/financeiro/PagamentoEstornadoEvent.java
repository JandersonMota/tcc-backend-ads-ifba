package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um pagamento foi desfeito (HU24), com o que ele tinha; a receita ou a despesa dele saiu junto. */
public record PagamentoEstornadoEvent(UUID tenantId, UUID contaId, TipoConta tipo, DadosPagamento dados,
		UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
