package br.com.juridora.documento;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * Um documento foi excluído pela rota (HU33). Os que saem junto com o dono (cliente, processo,
 * atividade ou contrato excluído) não geram este evento: a exclusão do dono já é auditada.
 */
public record DocumentoExcluidoEvent(UUID tenantId, UUID documentoId, DadosDocumento dados, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
