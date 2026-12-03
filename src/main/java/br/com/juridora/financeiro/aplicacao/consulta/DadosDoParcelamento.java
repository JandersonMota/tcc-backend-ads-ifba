package br.com.juridora.financeiro.aplicacao.consulta;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Parcelamento;

/**
 * Parcelamento como os casos de uso o expõem (HU31): o que foi informado ao parcelar e as parcelas,
 * da primeira à última.
 *
 * @param valorTotal o informado ao parcelar, com duas casas (RN22); as parcelas podem ter sido
 *                   ajustadas depois
 * @param parcelas   {@link DadosDaContaReceber} ou {@link DadosDaContaPagar}
 * @param criadoPor  usuário que parcelou
 */
public record DadosDoParcelamento<T>(UUID id, String descricao, BigDecimal valorTotal, int quantidade,
		LocalDate primeiroVencimento, List<T> parcelas, UUID criadoPor, Instant criadoEm) {

	public static <T> DadosDoParcelamento<T> de(Parcelamento parcelamento, List<T> parcelas) {
		return new DadosDoParcelamento<>(parcelamento.getId(), parcelamento.getDescricao(),
				parcelamento.getValorTotal().valor(), parcelamento.getQuantidade(),
				parcelamento.getPrimeiroVencimento(), List.copyOf(parcelas), parcelamento.getCreatedBy(),
				parcelamento.getCreatedAt());
	}

}
