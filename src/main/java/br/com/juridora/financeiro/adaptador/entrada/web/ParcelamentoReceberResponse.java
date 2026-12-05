package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaReceber;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoParcelamento;
import org.jspecify.annotations.Nullable;

/**
 * Parcelamento de contas a receber nas respostas (HU31): o que foi informado ao parcelar e as
 * parcelas, da primeira à última.
 */
record ParcelamentoReceberResponse(UUID id, String descricao, BigDecimal valorTotal, int quantidade,
		LocalDate primeiroVencimento, List<ContaReceberResponse> parcelas, @Nullable UUID criadoPor, Instant criadoEm) {

	static ParcelamentoReceberResponse de(DadosDoParcelamento<DadosDaContaReceber> parcelamento) {
		return new ParcelamentoReceberResponse(parcelamento.id(), parcelamento.descricao(), parcelamento.valorTotal(),
				parcelamento.quantidade(), parcelamento.primeiroVencimento(),
				parcelamento.parcelas().stream().map(ContaReceberResponse::de).toList(), parcelamento.criadoPor(),
				parcelamento.criadoEm());
	}

}
