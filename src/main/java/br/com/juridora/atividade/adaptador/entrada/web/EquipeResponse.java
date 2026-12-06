package br.com.juridora.atividade.adaptador.entrada.web;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import br.com.juridora.atividade.aplicacao.consulta.DadosDaEquipe;
import br.com.juridora.identidade.UsuarioResumo;
import org.jspecify.annotations.Nullable;

/** Equipe nas respostas (HU28), com os membros em ordem de nome. */
record EquipeResponse(UUID id, String nome, @Nullable String descricao, List<Membro> membros, Instant criadaEm,
		Instant atualizadaEm) {

	/** Membro da equipe; desativado continua na lista com {@code ativo = false}. */
	record Membro(UUID id, String nome, String email, boolean ativo) {

		static Membro de(UsuarioResumo usuario) {
			return new Membro(usuario.id(), usuario.nome(), usuario.email(), usuario.ativo());
		}

	}

	static EquipeResponse de(DadosDaEquipe equipe) {
		return new EquipeResponse(equipe.id(), equipe.nome(), equipe.descricao(),
				equipe.membros().stream().map(Membro::de).toList(), equipe.criadaEm(), equipe.atualizadaEm());
	}

}
