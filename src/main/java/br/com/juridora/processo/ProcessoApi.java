package br.com.juridora.processo;

import java.util.Optional;
import java.util.UUID;

/**
 * API pública do módulo processo (HU18). Tudo roda no escritório da execução (tenant do token e
 * RLS): processo de outro escritório não é encontrado. Participa da transação de quem chama.
 */
public interface ProcessoApi {

	/**
	 * Processo a vincular a outro registro (atividade, HU18), travado para leitura
	 * ({@code FOR SHARE}) até o fim da transação de quem chama: enquanto o vínculo é gravado, o
	 * processo não pode ser excluído. Chame dentro da transação que grava o vínculo.
	 *
	 * @return vazio se não existir ou for de outro escritório
	 */
	Optional<ProcessoResumo> travarParaVinculo(UUID processoId);

	/** Quantidade de processos do escritório por status (dashboard, HU26). */
	ContagemDeProcessos contarPorStatus();

}
