package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * Um pagamento foi registrado numa conta (HU24, RF30): recebimento, se a conta é a receber. A
 * receita ou a despesa dele já foi gravada (RN19).
 */
public record PagamentoRegistradoEvent(UUID tenantId, UUID contaId, TipoConta tipo, DadosPagamento dados,
		UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
