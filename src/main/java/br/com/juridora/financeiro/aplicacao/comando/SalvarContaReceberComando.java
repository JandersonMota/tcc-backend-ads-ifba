package br.com.juridora.financeiro.aplicacao.comando;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Classificacao;

/**
 * Dados de uma conta a receber para registrar ou substituir (HU23); o domínio valida. O honorário é
 * opcional ({@code null} para cobrança avulsa); a categoria (de receita) e o centro de custo também
 * (HU31).
 */
public record SalvarContaReceberComando(UUID clienteId, UUID honorarioId, String descricao, BigDecimal valor,
		LocalDate vencimento, UUID categoriaId, UUID centroCustoId) {

	/** Sem categoria nem centro de custo. */
	public SalvarContaReceberComando(UUID clienteId, UUID honorarioId, String descricao, BigDecimal valor,
			LocalDate vencimento) {
		this(clienteId, honorarioId, descricao, valor, vencimento, null, null);
	}

	public Classificacao classificacao() {
		return new Classificacao(categoriaId, centroCustoId);
	}

}
