package br.com.juridora.financeiro.aplicacao.comando;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Classificacao;

/**
 * Dados de uma receita ou despesa avulsa para registrar ou substituir (HU25); o domínio valida.
 * Categoria (do tipo do lançamento) e centro de custo opcionais (HU31).
 */
public record SalvarLancamentoComando(String descricao, BigDecimal valor, LocalDate data, UUID categoriaId,
		UUID centroCustoId) {

	/** Sem categoria nem centro de custo. */
	public SalvarLancamentoComando(String descricao, BigDecimal valor, LocalDate data) {
		this(descricao, valor, data, null, null);
	}

	public Classificacao classificacao() {
		return new Classificacao(categoriaId, centroCustoId);
	}

}
