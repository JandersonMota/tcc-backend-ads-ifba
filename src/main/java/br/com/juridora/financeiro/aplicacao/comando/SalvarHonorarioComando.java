package br.com.juridora.financeiro.aplicacao.comando;

import java.math.BigDecimal;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.TipoHonorario;

/**
 * Dados de um honorário para registrar ou substituir (HU22); o domínio valida (cliente e processo
 * obrigatórios). O contrato (HU31) é opcional: {@code null} deixa o honorário sem contrato.
 */
public record SalvarHonorarioComando(UUID clienteId, UUID processoId, TipoHonorario tipo, BigDecimal valor,
		String descricao, UUID contratoId) {

	/** Sem contrato. */
	public SalvarHonorarioComando(UUID clienteId, UUID processoId, TipoHonorario tipo, BigDecimal valor,
			String descricao) {
		this(clienteId, processoId, tipo, valor, descricao, null);
	}

}
