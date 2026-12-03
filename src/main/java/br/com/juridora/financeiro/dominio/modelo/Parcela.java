package br.com.juridora.financeiro.dominio.modelo;

import java.time.LocalDate;

/**
 * Uma parcela calculada pelo {@link Parcelamento} (HU31), antes de virar conta.
 *
 * @param numero    de 1 até a quantidade de parcelas
 * @param descricao a do parcelamento com o número, ex.: {@code Honorários (2/3)}
 */
public record Parcela(int numero, String descricao, Dinheiro valor, LocalDate vencimento) {
}
