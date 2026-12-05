package br.com.juridora.atividade.adaptador.entrada.web;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.atividade.aplicacao.consulta.DadosDaAtividade;
import br.com.juridora.atividade.dominio.modelo.Prioridade;
import br.com.juridora.atividade.dominio.modelo.StatusAtividade;
import org.jspecify.annotations.Nullable;

/**
 * Atividade nas respostas (HU18); {@code statusAnterior} só vem preenchido quando bloqueada (HU20).
 * {@code responsavelId} vem vazio enquanto a atividade está na fila da equipe {@code equipeId} (HU28).
 */
record AtividadeResponse(UUID id, String titulo, @Nullable String descricao, @Nullable String tipo,
		StatusAtividade status, @Nullable StatusAtividade statusAnterior, Prioridade prioridade,
		@Nullable LocalDate prazo, @Nullable UUID clienteId, @Nullable UUID processoId,
		@Nullable UUID responsavelId, @Nullable UUID equipeId, @Nullable UUID criadaPor, Instant criadaEm,
		Instant atualizadaEm) {

	static AtividadeResponse de(DadosDaAtividade atividade) {
		return new AtividadeResponse(atividade.id(), atividade.titulo(), atividade.descricao(), atividade.tipo(),
				atividade.status(), atividade.statusAnterior(), atividade.prioridade(), atividade.prazo(),
				atividade.clienteId(), atividade.processoId(), atividade.responsavelId(), atividade.equipeId(),
				atividade.criadaPor(),
				atividade.criadaEm(), atividade.atualizadaEm());
	}

}
