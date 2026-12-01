/**
 * Módulo painel: dashboard com os indicadores jurídicos e financeiros do escritório (HU26, RF24).
 * Só leitura e sem tabelas: monta a resposta pelas APIs públicas do {@code cliente}
 * ({@link br.com.juridora.cliente.ClienteApi}), do {@code processo}
 * ({@link br.com.juridora.processo.ProcessoApi}), da {@code atividade}
 * ({@link br.com.juridora.atividade.AtividadeApi}) e do {@code financeiro}
 * ({@link br.com.juridora.financeiro.FinanceiroApi}). Nenhum módulo depende dele.
 */
package br.com.juridora.painel;
