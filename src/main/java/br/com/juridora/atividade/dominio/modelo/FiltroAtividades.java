package br.com.juridora.atividade.dominio.modelo;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;

/**
 * Filtro da lista de atividades (HU18, HU21, HU28).
 *
 * @param clienteId      só as atividades do cliente; {@code null} para não filtrar
 * @param processoId     só as atividades do processo; {@code null} para não filtrar
 * @param responsavelId  só as atividades com esse responsável ("minhas atividades"); {@code null} para não filtrar
 * @param status         os status aceitos; vazio ou {@code null} = {@link #PENDENTES} (decisão do autor em 30/11/2026)
 * @param prioridades    as prioridades aceitas; vazio ou {@code null} = todas
 * @param equipeId       só as atividades da equipe (HU28); {@code null} para não filtrar
 * @param membroId       só as atividades das equipes de que o usuário é membro (HU28); {@code null} para não filtrar
 * @param semResponsavel só as que estão na fila de uma equipe, sem responsável (HU28)
 */
public record FiltroAtividades(UUID clienteId, UUID processoId, UUID responsavelId, Set<StatusAtividade> status,
		Set<Prioridade> prioridades, UUID equipeId, UUID membroId, boolean semResponsavel) {

	/** Status que ainda pedem trabalho: tudo menos concluída e cancelada. */
	public static final Set<StatusAtividade> PENDENTES = Set.copyOf(EnumSet.complementOf(
			EnumSet.of(StatusAtividade.CONCLUIDA, StatusAtividade.CANCELADA)));

	public FiltroAtividades {
		status = status == null || status.isEmpty() ? PENDENTES : Set.copyOf(status);
		prioridades = prioridades == null ? Set.of() : Set.copyOf(prioridades);
		if (semResponsavel && responsavelId != null) {
			throw new ValidacaoException("Use responsavel=nenhum ou um responsável, não os dois.");
		}
	}

	/** Sem os filtros de equipe (HU21). */
	public FiltroAtividades(UUID clienteId, UUID processoId, UUID responsavelId, Set<StatusAtividade> status,
			Set<Prioridade> prioridades) {
		this(clienteId, processoId, responsavelId, status, prioridades, null, null, false);
	}

	/** Só pelos vínculos, com os status pendentes e todas as prioridades. */
	public FiltroAtividades(UUID clienteId, UUID processoId) {
		this(clienteId, processoId, null, null, null);
	}

}
