package br.com.juridora.processo;

/**
 * Quantidade de processos do escritório por status (dashboard, HU26).
 *
 * @param ativos      em andamento
 * @param suspensos   suspensos
 * @param desativados desativados (ainda contam no limite do plano, RN09)
 */
public record ContagemDeProcessos(long ativos, long suspensos, long desativados) {

	public long total() {
		return ativos + suspensos + desativados;
	}

}
