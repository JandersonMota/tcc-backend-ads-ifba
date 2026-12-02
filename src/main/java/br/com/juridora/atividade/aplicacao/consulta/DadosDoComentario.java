package br.com.juridora.atividade.aplicacao.consulta;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.ComentarioAtividade;

/** Comentário como os casos de uso o expõem (HU29). */
public record DadosDoComentario(UUID id, UUID atividadeId, String texto, UUID autorId, Instant criadoEm) {

	public static DadosDoComentario de(ComentarioAtividade comentario) {
		return new DadosDoComentario(comentario.getId(), comentario.getAtividadeId(), comentario.getTexto(),
				comentario.getCreatedBy(), comentario.getCreatedAt());
	}

}
