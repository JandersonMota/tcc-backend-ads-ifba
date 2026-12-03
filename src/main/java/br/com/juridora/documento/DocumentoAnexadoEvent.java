package br.com.juridora.documento;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um arquivo foi anexado a um cliente, processo, atividade ou contrato (HU33). */
public record DocumentoAnexadoEvent(UUID tenantId, UUID documentoId, DadosDocumento dados, UUID executadoPor,
		Instant ocorridoEm) implements EventoDominio {
}
