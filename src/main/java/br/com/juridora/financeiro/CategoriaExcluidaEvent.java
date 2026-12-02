package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma categoria sem uso foi excluída de vez (HU31). */
public record CategoriaExcluidaEvent(UUID tenantId, UUID categoriaId, String nome, String tipo, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
