package br.com.juridora.financeiro.aplicacao.comando;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Classificacao;

/**
 * Dados para parcelar uma conta a pagar (HU31): o valor total vira {@code parcelas} contas ao
 * fornecedor, com vencimentos mensais a partir de {@code primeiroVencimento}. A categoria (de
 * despesa) e o centro de custo são opcionais e valem para todas as parcelas. O domínio valida.
 */
public record ParcelarContaPagarComando(String fornecedor, String descricao, BigDecimal valorTotal, Integer parcelas,
		LocalDate primeiroVencimento, UUID categoriaId, UUID centroCustoId) {

	public Classificacao classificacao() {
		return new Classificacao(categoriaId, centroCustoId);
	}

}
