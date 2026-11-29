package br.com.juridora.processo.aplicacao.consulta;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Movimentacao;
import br.com.juridora.processo.dominio.modelo.OrigemMovimentacao;

/**
 * Movimentação do processo como os casos de uso a expõem (HU16).
 *
 * @param registradaPor usuário que registrou
 * @param registradaEm momento do registro (desempata movimentações da mesma data)
 */
public record DadosDaMovimentacao(UUID id, LocalDate data, String descricao, OrigemMovimentacao origem,
		UUID registradaPor, Instant registradaEm) {

	public static DadosDaMovimentacao de(Movimentacao movimentacao) {
		return new DadosDaMovimentacao(movimentacao.getId(), movimentacao.getData(), movimentacao.getDescricao(),
				movimentacao.getOrigem(), movimentacao.getCreatedBy(), movimentacao.getCreatedAt());
	}

}
