package br.com.juridora.atividade;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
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

	/**
	 * Confere que a atividade existe e a trava para leitura ({@code FOR SHARE}) até o fim da transação
	 * de quem chama (documentos, HU33): enquanto o vínculo é gravado, ela não pode ser excluída.
	 * Chame dentro da transação que grava o vínculo.
	 *
	 * @return {@code false} se não existir ou for de outro escritório
	 */
	boolean travarParaVinculo(UUID atividadeId);

	/** A equipe do escritório (notificações da fila da equipe, HU34). De outro escritório: vazio. */
	Optional<EquipeResumo> equipe(UUID equipeId);

}
