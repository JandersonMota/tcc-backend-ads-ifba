package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma categoria de receitas ou de despesas foi criada (HU31); {@code tipo} é {@code RECEITA} ou {@code DESPESA}. */
public record CategoriaCriadaEvent(UUID tenantId, UUID categoriaId, String nome, String tipo, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
