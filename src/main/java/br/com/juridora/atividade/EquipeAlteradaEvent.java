package br.com.juridora.atividade;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** O nome ou a descrição de uma equipe mudou (HU28); só é publicado quando algo mudou de fato. */
public record EquipeAlteradaEvent(UUID tenantId, UUID equipeId, String nomeAnterior, String descricaoAnterior,
		String nome, String descricao, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
