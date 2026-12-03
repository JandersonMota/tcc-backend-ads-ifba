package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.consulta.DadosDoContrato;
import br.com.juridora.financeiro.dominio.modelo.StatusContrato;

/**
 * Contrato nas respostas (HU31): status gravado, {@code vencido} calculado (vigente com o fim já
 * passado), a soma dos honorários ligados e quanto ainda cabe neles.
 */
record ContratoResponse(UUID id, UUID clienteId, UUID processoId, String objeto, BigDecimal valor,
		LocalDate inicio, LocalDate fim, StatusContrato status, boolean vencido, BigDecimal valorHonorarios,
		BigDecimal valorDisponivel, UUID criadoPor, Instant criadoEm, Instant atualizadoEm) {

	static ContratoResponse de(DadosDoContrato contrato) {
		return new ContratoResponse(contrato.id(), contrato.clienteId(), contrato.processoId(), contrato.objeto(),
				contrato.valor(), contrato.inicio(), contrato.fim(), contrato.status(), contrato.vencido(),
				contrato.valorHonorarios(), contrato.valorDisponivel(), contrato.criadoPor(), contrato.criadoEm(),
				contrato.atualizadoEm());
	}

}
