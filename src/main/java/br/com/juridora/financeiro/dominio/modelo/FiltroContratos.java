package br.com.juridora.financeiro.dominio.modelo;

import java.util.Set;
import java.util.UUID;

/**
 * Filtros da lista de contratos (HU31); {@code null} ou vazio não filtra.
 *
 * @param status  os status gravados aceitos
 * @param vencido {@code true}: só os vigentes com o fim já passado; {@code false}: só os demais
 */
public record FiltroContratos(UUID clienteId, UUID processoId, Set<StatusContrato> status, Boolean vencido) {

	public static final FiltroContratos TODOS = new FiltroContratos(null, null, null, null);

	public FiltroContratos {
		status = status == null ? Set.of() : Set.copyOf(status);
	}

}
