/**
 * Módulo financeiro: honorários, receitas, despesas, contas e pagamentos. API pública do módulo:
 * os eventos publicados ({@code Honorario*Event}, com {@link br.com.juridora.financeiro.DadosHonorario})
 * e, quando outro módulo precisar consultar o financeiro, a interface {@code FinanceiroApi}.
 * <p>
 * Depende das APIs do {@code cliente} e do {@code processo} (vínculos do honorário, HU22) e
 * implementa as portas {@code VinculosFinanceirosDoCliente} e {@code VinculosFinanceirosDoProcesso}:
 * cliente e processo com honorário não são excluídos.
 */
package br.com.juridora.financeiro;
