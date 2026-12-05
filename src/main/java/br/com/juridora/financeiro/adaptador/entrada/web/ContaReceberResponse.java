package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaReceber;
import br.com.juridora.financeiro.dominio.modelo.StatusConta;
import org.jspecify.annotations.Nullable;

/**
 * Conta a receber nas respostas (HU23, HU24); valores com duas casas (RN22), o status como o
 * usuário vê, quanto já foi recebido e quanto falta, a categoria e o centro de custo (HU31) e, na
 * parcela, o parcelamento e o número dela (HU31).
 */
record ContaReceberResponse(UUID id, UUID clienteId, @Nullable UUID honorarioId, String descricao, BigDecimal valor,
		BigDecimal valorPago, BigDecimal saldo, LocalDate vencimento, StatusConta status,
		@Nullable UUID categoriaId, @Nullable UUID centroCustoId, @Nullable UUID parcelamentoId,
		@Nullable Integer parcela, @Nullable UUID criadoPor, Instant criadoEm, Instant atualizadoEm) {

	static ContaReceberResponse de(DadosDaContaReceber conta) {
		return new ContaReceberResponse(conta.id(), conta.clienteId(), conta.honorarioId(), conta.descricao(),
				conta.valor(), conta.valorPago(), conta.saldo(), conta.vencimento(), conta.status(), conta.categoriaId(),
				conta.centroCustoId(), conta.parcelamentoId(), conta.parcela(), conta.criadoPor(), conta.criadoEm(),
				conta.atualizadoEm());
	}

}
