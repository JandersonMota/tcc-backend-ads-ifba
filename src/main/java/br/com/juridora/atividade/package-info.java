/**
 * Módulo atividade: atividades, delegação, equipes e comentários. API pública do módulo: os
 * eventos publicados ({@code Atividade*Event}, com {@link br.com.juridora.atividade.DadosAtividade})
 * e a {@link br.com.juridora.atividade.AtividadeApi}, só de leitura, usada pelo dashboard (HU26).
 * <p>
 * Depende das APIs do {@code cliente} e do {@code processo} (vínculos, HU18) e consome os eventos
 * de exclusão deles para desvincular as atividades.
 */
package br.com.juridora.atividade;
