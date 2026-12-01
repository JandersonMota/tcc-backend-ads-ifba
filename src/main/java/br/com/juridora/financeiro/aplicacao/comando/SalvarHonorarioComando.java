package br.com.juridora.financeiro.aplicacao.comando;

import java.math.BigDecimal;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.TipoHonorario;

/**
 * Dados de um honorário para registrar ou substituir (HU22); o domínio valida (cliente e processo
 * obrigatórios).
 */
public record SalvarHonorarioComando(UUID clienteId, UUID processoId, TipoHonorario tipo, BigDecimal valor,
		String descricao) {
}
