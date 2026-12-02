package br.com.juridora.financeiro.adaptador.entrada.web;

import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Classificacao;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Corpo de {@code PUT /api/financeiro/contas-receber/{id}/classificacao} e de
 * {@code /contas-pagar/{id}/classificacao} (HU31): substitui a categoria e o centro de custo da
 * conta; ausente ou {@code null} tira.
 */
record ClassificacaoRequest(
		@Schema(description = "Categoria do tipo da conta (receita ou despesa); opcional")
		UUID categoriaId,

		@Schema(description = "Centro de custo; opcional")
		UUID centroCustoId) {

	Classificacao paraClassificacao() {
		return new Classificacao(categoriaId, centroCustoId);
	}

}
