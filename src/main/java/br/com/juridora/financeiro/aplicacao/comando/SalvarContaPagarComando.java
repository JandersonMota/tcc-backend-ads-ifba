package br.com.juridora.financeiro.aplicacao.comando;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Classificacao;

/**
 * Dados de uma conta a pagar para registrar ou substituir (HU23); o domínio valida. Categoria (de
 * despesa) e centro de custo opcionais (HU31).
 */
public record SalvarContaPagarComando(String fornecedor, String descricao, BigDecimal valor, LocalDate vencimento,
		UUID categoriaId, UUID centroCustoId) {

	/** Sem categoria nem centro de custo. */
	public SalvarContaPagarComando(String fornecedor, String descricao, BigDecimal valor, LocalDate vencimento) {
		this(fornecedor, descricao, valor, vencimento, null, null);
	}

	public Classificacao classificacao() {
		return new Classificacao(categoriaId, centroCustoId);
	}

}
