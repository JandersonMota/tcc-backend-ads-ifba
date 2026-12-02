package br.com.juridora.atividade.dominio.repositorio;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.Equipe;

/**
 * Porta de persistência das equipes (HU28). Tudo roda no escritório da execução (tenant do token,
 * {@code @TenantId} e RLS): equipe de outro escritório não é encontrada.
 */
public interface EquipeRepositorio {

	/**
	 * Grava uma equipe nova ou as alterações de uma existente.
	 *
	 * @throws br.com.juridora.atividade.dominio.modelo.NomeDeEquipeJaUsadoException se o nome já for de outra equipe
	 */
	Equipe gravar(Equipe equipe);

	Optional<Equipe> buscar(UUID id);

	/** Busca travando a equipe ({@code FOR UPDATE}) até o fim da transação: alterar e excluir. */
	Optional<Equipe> buscarParaAlterar(UUID id);

	/**
	 * Busca travando a equipe para leitura ({@code FOR SHARE}): ela não é excluída nem muda de
	 * membros enquanto uma atividade é delegada a ela.
	 */
	Optional<Equipe> buscarParaVincular(UUID id);

	/** Todas as equipes do escritório, em ordem de nome. */
	List<Equipe> listar();

	/** Apaga a equipe e os membros imediatamente. */
	void excluir(Equipe equipe);

}
