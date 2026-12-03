package br.com.juridora.financeiro.aplicacao.comando;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Dados de um contrato para registrar ou substituir (HU31); o domínio valida (cliente, objeto,
 * valor e início obrigatórios; processo e fim opcionais).
 */
public record SalvarContratoComando(UUID clienteId, UUID processoId, String objeto, BigDecimal valor,
		LocalDate inicio, LocalDate fim) {
}
