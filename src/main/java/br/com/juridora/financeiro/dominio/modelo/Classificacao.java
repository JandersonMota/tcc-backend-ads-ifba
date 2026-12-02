package br.com.juridora.financeiro.dominio.modelo;

import java.util.UUID;

/**
 * Categoria e centro de custo de uma conta ou de uma receita ou despesa (HU31, RF32, RF33); os dois
 * são opcionais ({@code null} = sem).
 */
public record Classificacao(UUID categoriaId, UUID centroCustoId) {

	public static final Classificacao NENHUMA = new Classificacao(null, null);

}
