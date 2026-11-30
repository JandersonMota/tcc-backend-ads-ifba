/**
 * Módulo atividade: atividades, delegação, equipes e comentários. API pública do módulo: os
 * eventos publicados ({@code Atividade*Event}, com {@link br.com.juridora.atividade.DadosAtividade})
 * e, quando outro módulo precisar consultar atividades, a interface {@code AtividadeApi}.
 * <p>
 * Depende das APIs do {@code cliente} e do {@code processo} (vínculos, HU18) e consome os eventos
 * de exclusão deles para desvincular as atividades.
 */
package br.com.juridora.atividade;
