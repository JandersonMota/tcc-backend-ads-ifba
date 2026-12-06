package br.com.juridora.processo.adaptador.entrada.web;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.processo.aplicacao.consulta.DadosDaMovimentacao;
import br.com.juridora.processo.dominio.modelo.OrigemMovimentacao;
import org.jspecify.annotations.Nullable;

/** Movimentação do processo nas respostas (HU16). */
record MovimentacaoResponse(UUID id, LocalDate data, String descricao, OrigemMovimentacao origem,
		@Nullable UUID registradaPor, Instant registradaEm) {

	static MovimentacaoResponse de(DadosDaMovimentacao movimentacao) {
		return new MovimentacaoResponse(movimentacao.id(), movimentacao.data(), movimentacao.descricao(),
				movimentacao.origem(), movimentacao.registradaPor(), movimentacao.registradaEm());
	}

}
