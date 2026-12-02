package br.com.juridora.atividade.aplicacao.consulta;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.Equipe;
import br.com.juridora.identidade.UsuarioResumo;

/**
 * Equipe como os casos de uso a expõem (HU28), com os membros em ordem de nome (ativos e
 * desativados).
 */
public record DadosDaEquipe(UUID id, String nome, String descricao, List<UsuarioResumo> membros, Instant criadaEm,
		Instant atualizadaEm) {

	public DadosDaEquipe {
		membros = List.copyOf(membros);
	}

	/** @param membros os membros da equipe vindos da identidade */
	public static DadosDaEquipe de(Equipe equipe, List<UsuarioResumo> membros) {
		return new DadosDaEquipe(equipe.getId(), equipe.getNome(), equipe.getDescricao(), membros,
				equipe.getCreatedAt(), equipe.getUpdatedAt());
	}

}
