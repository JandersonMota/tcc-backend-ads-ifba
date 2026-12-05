package br.com.juridora.atividade.adaptador.entrada.web;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.atividade.aplicacao.consulta.DadosDoComentario;
import org.jspecify.annotations.Nullable;

/** Comentário nas respostas (HU29). */
record ComentarioResponse(UUID id, UUID atividadeId, String texto, @Nullable UUID autorId, Instant criadoEm) {

	static ComentarioResponse de(DadosDoComentario comentario) {
		return new ComentarioResponse(comentario.id(), comentario.atividadeId(), comentario.texto(),
				comentario.autorId(), comentario.criadoEm());
	}

}
