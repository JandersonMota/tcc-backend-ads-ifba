/**
 * Contrato do backup e da exportação dos dados do escritório (HU35, ADR-006): cada módulo
 * implementa uma {@link br.com.juridora.compartilhado.exportacao.FonteDeExportacao} para as suas
 * tabelas, e o módulo {@code portabilidade} junta todas num pacote, sem depender dos módulos.
 */
package br.com.juridora.compartilhado.exportacao;
