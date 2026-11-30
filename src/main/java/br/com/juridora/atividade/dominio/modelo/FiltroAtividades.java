package br.com.juridora.atividade.dominio.modelo;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * Filtro da lista de atividades (HU18, HU21).
 *
 * @param clienteId     só as atividades do cliente; {@code null} para não filtrar
 * @param processoId    só as atividades do processo; {@code null} para não filtrar
 * @param responsavelId só as atividades com esse responsável ("minhas atividades"); {@code null} para não filtrar
 * @param status        os status aceitos; vazio ou {@code null} = {@link #PENDENTES} (decisão do autor em 30/11/2026)
 * @param prioridades   as prioridades aceitas; vazio ou {@code null} = todas
 */
public record FiltroAtividades(UUID clienteId, UUID processoId, UUID responsavelId, Set<StatusAtividade> status,
		Set<Prioridade> prioridades) {

	/** Status que ainda pedem trabalho: tudo menos concluída e cancelada. */
	public static final Set<StatusAtividade> PENDENTES = Set.copyOf(EnumSet.complementOf(
			EnumSet.of(StatusAtividade.CONCLUIDA, StatusAtividade.CANCELADA)));

	public FiltroAtividades {
		status = status == null || status.isEmpty() ? PENDENTES : Set.copyOf(status);
		prioridades = prioridades == null ? Set.of() : Set.copyOf(prioridades);
	}

	/** Só pelos vínculos, com os status pendentes e todas as prioridades. */
	public FiltroAtividades(UUID clienteId, UUID processoId) {
		this(clienteId, processoId, null, null, null);
	}

}
