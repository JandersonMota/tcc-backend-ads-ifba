package br.com.juridora.portabilidade;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/**
 * O proprietário pediu um backup ou uma exportação (HU35). Consumido pela auditoria e pela tarefa
 * que gera o pacote, depois do commit.
 *
 * @param tipo      {@code BACKUP} ou {@code EXPORTACAO}
 * @param formato   {@code JSON} ou {@code CSV}
 * @param conjuntos os conjuntos de dados ({@code CLIENTES}...)
 */
public record PortabilidadeSolicitadaEvent(UUID tenantId, UUID solicitacaoId, String tipo, String formato,
		List<String> conjuntos, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {

	public PortabilidadeSolicitadaEvent {
		conjuntos = List.copyOf(conjuntos);
	}

}
