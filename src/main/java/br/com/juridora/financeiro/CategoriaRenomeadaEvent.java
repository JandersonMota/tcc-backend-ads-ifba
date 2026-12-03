package br.com.juridora.financeiro;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma categoria foi renomeada (HU31); só é publicado quando o nome mudou de fato. */
public record CategoriaRenomeadaEvent(UUID tenantId, UUID categoriaId, String nomeAnterior, String nome,
		UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
