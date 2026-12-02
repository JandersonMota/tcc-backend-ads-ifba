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
 * @param statusAnterior status antes do bloqueio; só preenchido quando bloqueada (RN15)
 * @param criadaPor usuário que criou
 */
public record DadosDaAtividade(UUID id, String titulo, String descricao, String tipo, StatusAtividade status,
		StatusAtividade statusAnterior,
		Prioridade prioridade, LocalDate prazo, UUID clienteId, UUID processoId, UUID responsavelId, UUID equipeId,
		UUID criadaPor, Instant criadaEm, Instant atualizadaEm) {

	public static DadosDaAtividade de(Atividade atividade) {
		return new DadosDaAtividade(atividade.getId(), atividade.getTitulo(), atividade.getDescricao(),
				atividade.getTipo(), atividade.getStatus(), atividade.getStatusAnterior(), atividade.getPrioridade(),
				atividade.getPrazo(),
				atividade.getClienteId(), atividade.getProcessoId(), atividade.getResponsavelId(), atividade.getEquipeId(),
				atividade.getCreatedBy(), atividade.getCreatedAt(), atividade.getUpdatedAt());
	}

}
