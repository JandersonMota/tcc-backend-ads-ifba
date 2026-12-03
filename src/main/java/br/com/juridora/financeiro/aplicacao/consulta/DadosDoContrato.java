package br.com.juridora.financeiro.aplicacao.consulta;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Contrato;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.StatusContrato;

/**
 * Contrato como os casos de uso o expõem (HU31).
 *
 * @param status           status gravado
 * @param vencido          vigente com o fim antes de hoje (fuso {@code America/Sao_Paulo})
 * @param valorHonorarios  soma dos honorários ligados ao contrato
 * @param valorDisponivel  quanto ainda cabe em honorários ({@code valor - valorHonorarios})
 * @param criadoPor        usuário que registrou
 */
public record DadosDoContrato(UUID id, UUID clienteId, UUID processoId, String objeto, BigDecimal valor,
		LocalDate inicio, LocalDate fim, StatusContrato status, boolean vencido, BigDecimal valorHonorarios,
		BigDecimal valorDisponivel, UUID criadoPor, Instant criadoEm, Instant atualizadoEm) {

	public static DadosDoContrato de(Contrato contrato, Dinheiro honorarios, LocalDate hoje) {
		return new DadosDoContrato(contrato.getId(), contrato.getClienteId(), contrato.getProcessoId(),
				contrato.getObjeto(), contrato.getValor().valor(), contrato.getInicio(), contrato.getFim(),
				contrato.getStatus(), contrato.vencido(hoje), honorarios.valor(),
				contrato.getValor().subtrair(honorarios).valor(), contrato.getCreatedBy(), contrato.getCreatedAt(),
				contrato.getUpdatedAt());
	}

}
