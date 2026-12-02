package br.com.juridora.atividade.aplicacao.consulta;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.com.juridora.atividade.dominio.modelo.Equipe;
import br.com.juridora.atividade.dominio.modelo.EquipeNaoEncontradaException;
import br.com.juridora.atividade.dominio.repositorio.EquipeRepositorio;
import br.com.juridora.identidade.IdentidadeApi;
import br.com.juridora.identidade.UsuarioResumo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lista e detalha as equipes do escritório (HU28), com os membros vindos da identidade; equipe de
 * outro escritório responde 404 (RN02). Também monta a resposta dos casos de uso que alteram.
 */
@Service
public class ConsultarEquipesCasoDeUso {

	private final EquipeRepositorio equipes;

	private final IdentidadeApi identidadeApi;

	ConsultarEquipesCasoDeUso(EquipeRepositorio equipes, IdentidadeApi identidadeApi) {
		this.equipes = equipes;
		this.identidadeApi = identidadeApi;
	}

	/** Todas as equipes, em ordem de nome; os membros saem numa só consulta à identidade. */
	@Transactional(readOnly = true)
	public List<DadosDaEquipe> listar() {
		List<Equipe> todas = equipes.listar();
		Set<UUID> membros = new HashSet<>();
		todas.forEach(equipe -> membros.addAll(equipe.getMembroIds()));
		Map<UUID, UsuarioResumo> usuarios = usuarios(membros);
		return todas.stream().map(equipe -> DadosDaEquipe.de(equipe, membrosDe(equipe, usuarios))).toList();
	}

	/** @throws EquipeNaoEncontradaException se não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public DadosDaEquipe buscar(UUID id) {
		return dados(equipes.buscar(id).orElseThrow(EquipeNaoEncontradaException::new));
	}

	/** A equipe com os membros, na transação de quem chama. */
	public DadosDaEquipe dados(Equipe equipe) {
		return DadosDaEquipe.de(equipe, membrosDe(equipe, usuarios(equipe.getMembroIds())));
	}

	private Map<UUID, UsuarioResumo> usuarios(Collection<UUID> ids) {
		return ids.isEmpty() ? Map.of()
				: identidadeApi.usuarios(ids).stream().collect(Collectors.toMap(UsuarioResumo::id, Function.identity()));
	}

	/** Em ordem de nome, sem diferenciar maiúsculas. */
	private static List<UsuarioResumo> membrosDe(Equipe equipe, Map<UUID, UsuarioResumo> usuarios) {
		return equipe.getMembroIds().stream().map(usuarios::get).filter(Objects::nonNull)
				.sorted(Comparator.comparing(UsuarioResumo::nome, String.CASE_INSENSITIVE_ORDER)
						.thenComparing(UsuarioResumo::id))
				.toList();
	}

}
