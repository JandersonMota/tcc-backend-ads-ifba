package br.com.juridora.atividade.dominio.modelo;

import java.util.UUID;

/**
 * Filtro da lista de atividades (HU18). Responsável, status e prioridade entram na HU21.
 *
 * @param clienteId  só as atividades do cliente; {@code null} para não filtrar
 * @param processoId só as atividades do processo; {@code null} para não filtrar
 */
public record FiltroAtividades(UUID clienteId, UUID processoId) {
}
