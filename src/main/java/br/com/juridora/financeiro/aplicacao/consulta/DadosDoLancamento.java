package br.com.juridora.financeiro.aplicacao.consulta;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Lancamento;
import br.com.juridora.financeiro.dominio.modelo.OrigemLancamento;

/**
 * Receita ou despesa como os casos de uso a expõem (HU25).
 *
 * @param valor       com duas casas (RN22)
 * @param origem      avulsa ou gerada por pagamento
 * @param pagamentoId o pagamento que a gerou, ou {@code null}
 * @param categoriaId   categoria do tipo do lançamento, opcional (HU31); a gerada por pagamento herda a da conta
 * @param centroCustoId centro de custo, opcional (HU31)
 * @param criadoPor   usuário que registrou
 */
public record DadosDoLancamento(UUID id, String descricao, BigDecimal valor, LocalDate data, OrigemLancamento origem,
		UUID pagamentoId, UUID categoriaId, UUID centroCustoId, UUID criadoPor, Instant criadoEm,
		Instant atualizadoEm) {

	public static DadosDoLancamento de(Lancamento lancamento) {
		return new DadosDoLancamento(lancamento.getId(), lancamento.getDescricao(), lancamento.getValor().valor(),
				lancamento.getData(), OrigemLancamento.de(lancamento), lancamento.getPagamentoId(),
				lancamento.getClassificacao().categoriaId(), lancamento.getClassificacao().centroCustoId(),
				lancamento.getCreatedBy(), lancamento.getCreatedAt(), lancamento.getUpdatedAt());
	}

}
