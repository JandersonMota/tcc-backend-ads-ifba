package br.com.juridora.financeiro.dominio.modelo;

import java.util.UUID;

/**
 * Filtros da lista de honorários (HU22); {@code null} não filtra. Cliente e processo servem às
 * abas "financeiro" do cliente e do processo.
 */
public record FiltroHonorarios(UUID clienteId, UUID processoId, TipoHonorario tipo) {

	public static final FiltroHonorarios TODOS = new FiltroHonorarios(null, null, null);

}
