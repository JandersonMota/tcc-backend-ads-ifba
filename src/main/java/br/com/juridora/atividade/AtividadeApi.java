package br.com.juridora.atividade;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * API pública do módulo atividade (HU26). Só leitura; tudo roda no escritório da execução (tenant
 * do token e RLS) e participa da transação de quem chama.
 */
public interface AtividadeApi {

	/**
	 * Contagem das atividades pendentes do escritório.
	 *
	 * @param usuarioId para contar as pendentes de que ele é o responsável
	 * @param hoje      o dia de hoje no fuso do escritório: prazo antes dele está vencido
	 * @param prazoAte  último dia dos prazos próximos (de hoje até ele, inclusive)
	 */
	IndicadoresDeAtividades indicadores(UUID usuarioId, LocalDate hoje, LocalDate prazoAte);

	/**
	 * As primeiras atividades pendentes de que o usuário é o responsável, na ordem de "minhas
	 * atividades" (HU21): prazo mais próximo, sem prazo no fim, depois a prioridade mais alta.
	 */
	List<AtividadeResumo> pendentesDoResponsavel(UUID usuarioId, int limite);

	/** A atividade existe no escritório (histórico, HU29)? De outro escritório: não. */
	boolean existe(UUID atividadeId);

}
