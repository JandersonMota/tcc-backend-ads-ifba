package br.com.juridora.financeiro.aplicacao.consulta;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.FormaPagamento;
import br.com.juridora.financeiro.dominio.modelo.Pagamento;

/**
 * Pagamento como os casos de uso o expõem (HU24).
 *
 * @param valor     com duas casas (RN22)
 * @param criadoPor usuário que registrou
 */
public record DadosDoPagamento(UUID id, UUID contaId, LocalDate data, BigDecimal valor, FormaPagamento forma,
		UUID criadoPor, Instant criadoEm) {

	public static DadosDoPagamento de(UUID contaId, Pagamento pagamento) {
		return new DadosDoPagamento(pagamento.getId(), contaId, pagamento.getData(), pagamento.getValor().valor(),
				pagamento.getForma(), pagamento.getCreatedBy(), pagamento.getCreatedAt());
	}

}
