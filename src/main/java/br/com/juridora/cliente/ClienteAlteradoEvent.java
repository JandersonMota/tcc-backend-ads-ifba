package br.com.juridora.cliente;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Os dados cadastrais de um cliente mudaram (HU13). Salvar os mesmos dados não publica o evento. */
public record ClienteAlteradoEvent(UUID tenantId, UUID clienteId, DadosCadastraisCliente anteriores,
		DadosCadastraisCliente atuais, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
