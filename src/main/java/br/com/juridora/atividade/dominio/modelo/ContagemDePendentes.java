package br.com.juridora.atividade.dominio.modelo;

/**
 * Contagem das atividades pendentes ({@link FiltroAtividades#PENDENTES}) do escritório.
 *
 * @param pendentes      todas as pendentes
 * @param doResponsavel  as pendentes do responsável pedido
 * @param prazosVencidos as pendentes com o prazo antes de hoje
 * @param prazosProximos as pendentes com o prazo de hoje até o limite pedido
 */
public record ContagemDePendentes(long pendentes, long doResponsavel, long prazosVencidos, long prazosProximos) {
}
