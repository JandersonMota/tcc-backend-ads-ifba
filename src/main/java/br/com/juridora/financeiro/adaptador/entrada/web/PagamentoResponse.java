package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.consulta.DadosDoPagamento;
import br.com.juridora.financeiro.dominio.modelo.FormaPagamento;
import org.jspecify.annotations.Nullable;

/** Pagamento de uma conta nas respostas (HU24); o valor vem com duas casas (RN22). */
record PagamentoResponse(UUID id, UUID contaId, LocalDate data, BigDecimal valor, FormaPagamento forma,
		@Nullable UUID criadoPor, Instant criadoEm) {

	static PagamentoResponse de(DadosDoPagamento pagamento) {
		return new PagamentoResponse(pagamento.id(), pagamento.contaId(), pagamento.data(), pagamento.valor(),
				pagamento.forma(), pagamento.criadoPor(), pagamento.criadoEm());
	}

	static List<PagamentoResponse> de(List<DadosDoPagamento> pagamentos) {
		return pagamentos.stream().map(PagamentoResponse::de).toList();
	}

}
