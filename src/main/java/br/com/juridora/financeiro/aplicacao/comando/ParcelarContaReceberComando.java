package br.com.juridora.financeiro.aplicacao.comando;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Classificacao;

/**
 * Dados para parcelar uma conta a receber (HU31): o valor total vira {@code parcelas} contas do
 * cliente, com vencimentos mensais a partir de {@code primeiroVencimento}. O honorário é opcional
 * (parcelas de um honorário do cliente); a categoria (de receita) e o centro de custo também, e
 * valem para todas as parcelas. O domínio valida.
 */
public record ParcelarContaReceberComando(UUID clienteId, UUID honorarioId, String descricao, BigDecimal valorTotal,
		Integer parcelas, LocalDate primeiroVencimento, UUID categoriaId, UUID centroCustoId) {

	public Classificacao classificacao() {
		return new Classificacao(categoriaId, centroCustoId);
	}

}
