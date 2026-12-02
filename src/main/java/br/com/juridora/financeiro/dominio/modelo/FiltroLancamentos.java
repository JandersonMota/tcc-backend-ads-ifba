package br.com.juridora.financeiro.dominio.modelo;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Filtros das listas de receitas e despesas (HU25); {@code null} não filtra.
 *
 * @param dataDe        data a partir dessa, inclusive
 * @param dataAte       data até essa, inclusive
 * @param origem        só as avulsas ou só as geradas por pagamento
 * @param categoriaId   só as da categoria (HU31)
 * @param centroCustoId só as do centro de custo (HU31)
 */
public record FiltroLancamentos(LocalDate dataDe, LocalDate dataAte, OrigemLancamento origem, UUID categoriaId,
		UUID centroCustoId) {

	public static final FiltroLancamentos TODOS = new FiltroLancamentos(null, null, null, null, null);

}
