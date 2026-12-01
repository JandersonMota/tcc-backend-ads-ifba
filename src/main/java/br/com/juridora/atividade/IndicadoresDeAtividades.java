package br.com.juridora.atividade;

/**
 * Atividades pendentes do escritório (todas menos concluídas e canceladas) para o dashboard (HU26).
 *
 * @param pendentes      pendentes do escritório
 * @param minhas         pendentes de que o usuário é o responsável
 * @param prazosVencidos pendentes com o prazo antes de hoje
 * @param prazosProximos pendentes com o prazo de hoje até o limite pedido
 */
public record IndicadoresDeAtividades(long pendentes, long minhas, long prazosVencidos, long prazosProximos) {
}
