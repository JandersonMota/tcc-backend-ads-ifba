package br.com.juridora.financeiro.aplicacao.consulta;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import br.com.juridora.financeiro.dominio.modelo.StatusConta;

/**
 * Conta a receber como os casos de uso a expõem (HU23, HU24).
 *
 * @param valor     com duas casas (RN22)
 * @param valorPago soma dos recebimentos (HU24)
 * @param saldo     quanto falta receber
 * @param status    como o usuário vê: aberta vencida é {@code ATRASADA} (RN18)
 * @param categoriaId   categoria de receita, opcional (HU31)
 * @param centroCustoId centro de custo, opcional (HU31)
 * @param parcelamentoId o parcelamento, só na parcela (HU31)
 * @param parcela       o número da parcela, só na parcela (HU31)
 * @param criadoPor usuário que registrou
 */
public record DadosDaContaReceber(UUID id, UUID clienteId, UUID honorarioId, String descricao, BigDecimal valor,
		BigDecimal valorPago, BigDecimal saldo, LocalDate vencimento, StatusConta status, UUID categoriaId,
		UUID centroCustoId, UUID parcelamentoId, Integer parcela, UUID criadoPor, Instant criadoEm,
		Instant atualizadoEm) {

	public static DadosDaContaReceber de(ContaReceber conta, LocalDate hoje) {
		return new DadosDaContaReceber(conta.getId(), conta.getClienteId(), conta.getHonorarioId(),
				conta.getDescricao(), conta.getValor().valor(), conta.valorPago().valor(), conta.saldo().valor(),
				conta.getVencimento(), conta.situacao(hoje), conta.getClassificacao().categoriaId(),
				conta.getClassificacao().centroCustoId(), conta.getParcelamentoId(), conta.getParcela(),
				conta.getCreatedBy(), conta.getCreatedAt(), conta.getUpdatedAt());
	}

}
