package br.com.juridora.processo;

import java.time.LocalDate;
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

	/** O processo existe no escritório (documentos, HU33)? De outro escritório: não. */
	boolean existe(UUID processoId);

	/** Resumo do processo do escritório, sem trava (notificações, HU34). De outro escritório: vazio. */
	Optional<ProcessoResumo> resumo(UUID processoId);

	/** Quantidade de processos do escritório por status (dashboard, HU26). */
	ContagemDeProcessos contarPorStatus();

	/**
	 * Prazos e audiências dos processos ativos para o dashboard (HU27): prazos pendentes vencidos
	 * (data final antes de {@code hoje}) e próximos (de {@code hoje} até {@code ate}), e as audiências
	 * agendadas de {@code hoje} até o fim de {@code ate}, no fuso dos escritórios.
	 *
	 * @param limite quantas audiências trazer na lista
	 */
	AgendaJuridica agenda(LocalDate hoje, LocalDate ate, int limite);

}
