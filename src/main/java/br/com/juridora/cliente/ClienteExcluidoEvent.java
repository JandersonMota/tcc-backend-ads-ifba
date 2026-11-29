package br.com.juridora.cliente;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * Um cliente foi excluído de vez (HU13). Leva só o tipo, o nome e o documento, o mínimo para a
 * auditoria dizer quem saiu sem guardar o resto dos dados pessoais (LGPD, necessidade).
 */
public record ClienteExcluidoEvent(UUID tenantId, UUID clienteId, String tipo, String nome, String documento,
		UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
