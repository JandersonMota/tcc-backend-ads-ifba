package br.com.juridora.cliente;

import java.util.UUID;

/**
 * Cliente como os outros módulos o veem (HU15).
 *
 * @param tipo      {@code PF} ou {@code PJ}
 * @param documento CPF ou CNPJ sem pontuação
 */
public record ClienteResumo(UUID id, String tipo, String nome, String documento, boolean ativo) {
}
