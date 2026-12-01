package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.consulta.DadosDoLancamento;
import br.com.juridora.financeiro.dominio.modelo.OrigemLancamento;

/**
 * Receita ou despesa nas respostas (HU25); o valor vem com duas casas (RN22). {@code origem} diz se
 * é avulsa ou gerada por um pagamento de conta ({@code pagamentoId}).
 */
record LancamentoResponse(UUID id, String descricao, BigDecimal valor, LocalDate data, OrigemLancamento origem,
		UUID pagamentoId, UUID criadoPor, Instant criadoEm, Instant atualizadoEm) {

	static LancamentoResponse de(DadosDoLancamento lancamento) {
		return new LancamentoResponse(lancamento.id(), lancamento.descricao(), lancamento.valor(), lancamento.data(),
				lancamento.origem(), lancamento.pagamentoId(), lancamento.criadoPor(), lancamento.criadoEm(),
				lancamento.atualizadoEm());
	}

}
