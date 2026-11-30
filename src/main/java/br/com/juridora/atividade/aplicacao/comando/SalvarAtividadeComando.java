package br.com.juridora.atividade.aplicacao.comando;

import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.Prioridade;

/**
 * Dados de uma atividade para criar ou substituir (HU18); o domínio valida. Cliente e processo
 * são opcionais ({@code null} sem vínculo).
 */
public record SalvarAtividadeComando(String titulo, String descricao, String tipo, Prioridade prioridade,
		LocalDate prazo, UUID clienteId, UUID processoId) {
}
