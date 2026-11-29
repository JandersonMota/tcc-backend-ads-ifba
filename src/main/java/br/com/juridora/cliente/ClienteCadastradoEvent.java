package br.com.juridora.cliente;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Um cliente foi cadastrado, já ativo (HU13). */
public record ClienteCadastradoEvent(UUID tenantId, UUID clienteId, DadosCadastraisCliente dados,
		UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
