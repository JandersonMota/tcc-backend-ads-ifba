package br.com.juridora.financeiro.aplicacao.consulta;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Honorario;
import br.com.juridora.financeiro.dominio.modelo.TipoHonorario;

/**
 * Honorário como os casos de uso o expõem (HU22).
 *
 * @param valor      total combinado, com duas casas (RN22)
 * @param contratoId contrato a que pertence (HU31), ou {@code null}
 * @param criadoPor  usuário que registrou
 */
public record DadosDoHonorario(UUID id, UUID clienteId, UUID processoId, TipoHonorario tipo, BigDecimal valor,
		String descricao, UUID contratoId, UUID criadoPor, Instant criadoEm, Instant atualizadoEm) {

	public static DadosDoHonorario de(Honorario honorario) {
		return new DadosDoHonorario(honorario.getId(), honorario.getClienteId(), honorario.getProcessoId(),
				honorario.getTipo(), honorario.getValor().valor(), honorario.getDescricao(), honorario.getContratoId(),
				honorario.getCreatedBy(), honorario.getCreatedAt(), honorario.getUpdatedAt());
	}

}
