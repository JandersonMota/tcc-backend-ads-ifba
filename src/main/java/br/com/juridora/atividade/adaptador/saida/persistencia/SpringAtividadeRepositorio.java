package br.com.juridora.atividade.adaptador.saida.persistencia;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.StatusAtividade;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Atividade}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringAtividadeRepositorio extends JpaRepository<Atividade, UUID>, JpaSpecificationExecutor<Atividade> {

	@Modifying(clearAutomatically = true)
	@Query("update Atividade a set a.clienteId = null, a.updatedAt = :agora where a.clienteId = :clienteId")
	int desvincularCliente(UUID clienteId, Instant agora);

	@Modifying(clearAutomatically = true)
	@Query("update Atividade a set a.processoId = null, a.updatedAt = :agora where a.processoId = :processoId")
	int desvincularProcesso(UUID processoId, Instant agora);

	/** {@code SELECT ... FOR UPDATE}. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from Atividade a where a.id = :id")
	Optional<Atividade> buscarComTravaDeEscrita(UUID id);

	/** {@code SELECT ... FOR SHARE}: impede a exclusão, mas não bloqueia outras leituras. */
	@Lock(LockModeType.PESSIMISTIC_READ)
	@Query("select a from Atividade a where a.id = :id")
	Optional<Atividade> buscarComTravaDeLeitura(UUID id);

	boolean existsByEquipeIdAndResponsavelIdIsNull(UUID equipeId);

	@Modifying(clearAutomatically = true)
	@Query("update Atividade a set a.equipeId = null, a.updatedAt = :agora where a.equipeId = :equipeId")
	int desvincularEquipe(UUID equipeId, Instant agora);

	/** Uma linha {@code [pendentes, do responsável, prazos vencidos, prazos próximos]}. */
	@Query("""
			select count(a),
			  coalesce(sum(case when a.responsavelId = :responsavelId then 1 else 0 end), 0),
			  coalesce(sum(case when a.prazo < :hoje then 1 else 0 end), 0),
			  coalesce(sum(case when a.prazo >= :hoje and a.prazo <= :prazoAte then 1 else 0 end), 0)
			from Atividade a where a.status in :pendentes""")
	List<Object[]> contarPendentes(Collection<StatusAtividade> pendentes, UUID responsavelId, LocalDate hoje,
			LocalDate prazoAte);

}
