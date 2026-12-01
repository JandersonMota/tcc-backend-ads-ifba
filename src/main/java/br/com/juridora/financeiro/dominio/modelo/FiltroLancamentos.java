package br.com.juridora.financeiro.dominio.modelo;

import java.time.LocalDate;

/**
 * Filtros das listas de receitas e despesas (HU25); {@code null} não filtra.
 *
 * @param dataDe  data a partir dessa, inclusive
 * @param dataAte data até essa, inclusive
 * @param origem  só as avulsas ou só as geradas por pagamento
 */
public record FiltroLancamentos(LocalDate dataDe, LocalDate dataAte, OrigemLancamento origem) {

	public static final FiltroLancamentos TODOS = new FiltroLancamentos(null, null, null);

}
