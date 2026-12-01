package br.com.juridora.processo.aplicacao.comando;

import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.PrioridadePrazo;

/**
 * Dados de um prazo para agendar ou substituir (HU27); o domínio valida.
 *
 * @param responsavelId {@code null}: quem agenda é o responsável; na edição, mantém o atual
 * @param prioridade {@code null}: {@code MEDIA}
 */
public record SalvarPrazoComando(String descricao, UUID responsavelId, LocalDate dataInicio, LocalDate dataFim,
		PrioridadePrazo prioridade) {
}
