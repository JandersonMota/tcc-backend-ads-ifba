package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaPagar;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoParcelamento;
import org.jspecify.annotations.Nullable;

/**
 * Parcelamento de contas a pagar nas respostas (HU31): o que foi informado ao parcelar e as
 * parcelas, da primeira à última.
 */
record ParcelamentoPagarResponse(UUID id, String descricao, BigDecimal valorTotal, int quantidade,
		LocalDate primeiroVencimento, List<ContaPagarResponse> parcelas, @Nullable UUID criadoPor, Instant criadoEm) {

	static ParcelamentoPagarResponse de(DadosDoParcelamento<DadosDaContaPagar> parcelamento) {
		return new ParcelamentoPagarResponse(parcelamento.id(), parcelamento.descricao(), parcelamento.valorTotal(),
				parcelamento.quantidade(), parcelamento.primeiroVencimento(),
				parcelamento.parcelas().stream().map(ContaPagarResponse::de).toList(), parcelamento.criadoPor(),
				parcelamento.criadoEm());
	}

}
