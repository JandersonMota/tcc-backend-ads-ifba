package br.com.juridora.financeiro.dominio.modelo;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/**
 * Filtros das listas de contas (HU23); {@code null} ou vazio não filtra.
 *
 * @param status        os status aceitos, como o usuário os vê ({@code ATRASADA} = aberta vencida)
 * @param vencimentoDe  vencimento a partir dessa data, inclusive
 * @param vencimentoAte vencimento até essa data, inclusive
 * @param clienteId     só contas a receber do cliente
 * @param honorarioId   só contas a receber do honorário
 * @param busca         só contas a pagar com o texto no fornecedor ou na descrição, sem diferenciar maiúsculas
 * @param categoriaId   só contas da categoria (HU31)
 * @param centroCustoId só contas do centro de custo (HU31)
 * @param parcelamentoId só as parcelas do parcelamento (HU31)
 */
public record FiltroContas(Set<StatusConta> status, LocalDate vencimentoDe, LocalDate vencimentoAte,
		UUID clienteId, UUID honorarioId, String busca, UUID categoriaId, UUID centroCustoId, UUID parcelamentoId) {

	public static final FiltroContas TODAS = new FiltroContas(null, null, null, null, null, null, null, null,
			null);

	public FiltroContas {
		status = status == null ? Set.of() : Set.copyOf(status);
		busca = busca == null || busca.isBlank() ? null : busca.strip();
	}

}
