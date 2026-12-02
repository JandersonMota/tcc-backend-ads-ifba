package br.com.juridora.atividade.adaptador.saida.persistencia;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.Equipe;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Equipe}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringEquipeRepositorio extends JpaRepository<Equipe, UUID> {

	List<Equipe> findAllByOrderByNomeAscIdAsc();

	/** {@code SELECT ... FOR UPDATE}. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select e from Equipe e where e.id = :id")
	Optional<Equipe> buscarComTravaDeEscrita(UUID id);

	/** {@code SELECT ... FOR SHARE}: impede a exclusão e a troca de membros, sem bloquear leituras. */
	@Lock(LockModeType.PESSIMISTIC_READ)
	@Query("select e from Equipe e where e.id = :id")
	Optional<Equipe> buscarComTravaDeLeitura(UUID id);

}
