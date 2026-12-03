package br.com.juridora.financeiro.dominio.modelo;

import java.util.UUID;

/**
 * Filtros da lista de honorários (HU22); {@code null} não filtra. Cliente e processo servem às
 * abas "financeiro" do cliente e do processo; o contrato, à aba de honorários do contrato (HU31).
 */
public record FiltroHonorarios(UUID clienteId, UUID processoId, TipoHonorario tipo, UUID contratoId) {

	public static final FiltroHonorarios TODOS = new FiltroHonorarios(null, null, null, null);

}
