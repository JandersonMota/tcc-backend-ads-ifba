package br.com.juridora.atividade.aplicacao.consulta;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.Prioridade;
import br.com.juridora.atividade.dominio.modelo.StatusAtividade;

/**
 * Atividade como os casos de uso a expõem (HU18).
 *
 * @param criadaPor usuário que criou
 */
public record DadosDaAtividade(UUID id, String titulo, String descricao, String tipo, StatusAtividade status,
		Prioridade prioridade, LocalDate prazo, UUID clienteId, UUID processoId, UUID responsavelId,
		UUID criadaPor, Instant criadaEm, Instant atualizadaEm) {

	public static DadosDaAtividade de(Atividade atividade) {
		return new DadosDaAtividade(atividade.getId(), atividade.getTitulo(), atividade.getDescricao(),
				atividade.getTipo(), atividade.getStatus(), atividade.getPrioridade(), atividade.getPrazo(),
				atividade.getClienteId(), atividade.getProcessoId(), atividade.getResponsavelId(),
				atividade.getCreatedBy(), atividade.getCreatedAt(), atividade.getUpdatedAt());
	}

}
