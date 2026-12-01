package br.com.juridora.atividade;

import java.time.LocalDate;
import java.util.UUID;

/** Resumo de uma atividade para outros módulos (dashboard, HU26). */
public record AtividadeResumo(UUID id, String titulo, String status, String prioridade, LocalDate prazo) {
}
