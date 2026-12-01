/**
 * Módulo financeiro: honorários, receitas, despesas, contas e pagamentos. API pública do módulo:
 * os eventos publicados ({@code Honorario*Event}, {@code Conta*Event}, {@code Pagamento*Event},
 * {@code Lancamento*Event}) e a {@link br.com.juridora.financeiro.FinanceiroApi}, só de leitura,
 * usada pelo dashboard (HU26).
 * <p>
 * Depende das APIs do {@code cliente} e do {@code processo} (vínculos do honorário, HU22) e
 * implementa as portas {@code VinculosFinanceirosDoCliente} e {@code VinculosFinanceirosDoProcesso}:
 * cliente e processo com honorário não são excluídos.
 */
package br.com.juridora.financeiro;
