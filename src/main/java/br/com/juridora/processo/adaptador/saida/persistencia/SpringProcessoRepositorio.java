package br.com.juridora.processo.adaptador.saida.persistencia;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Audiencia;
import br.com.juridora.processo.dominio.modelo.Processo;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Processo}; filtrado pelo tenant da sessão ({@code @TenantId}). */
interface SpringProcessoRepositorio extends JpaRepository<Processo, UUID>, JpaSpecificationExecutor<Processo> {

	/** {@code SELECT ... FOR UPDATE}. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from Processo p where p.id = :id")
	Optional<Processo> buscarComTravaDeEscrita(UUID id);

	/** {@code SELECT ... FOR SHARE}: impede a exclusão, mas não bloqueia outras leituras. */
	@Lock(LockModeType.PESSIMISTIC_READ)
	@Query("select p from Processo p where p.id = :id")
	Optional<Processo> buscarComTravaDeLeitura(UUID id);

	/** Há processo do escritório com o cliente (RN13)? */
	@Query("select count(p) > 0 from Processo p join p.clienteIds c where c = :clienteId")
	boolean existeComCliente(UUID clienteId);

	/** Linhas {@code [StatusProcesso, Long]}. */
	@Query("select p.status, count(p) from Processo p group by p.status")
	List<Object[]> contarPorStatus();

	/** Uma linha {@code [vencidos, proximos]} (somas nulas sem prazos). */
	@Query("""
			select sum(case when pr.dataFim < :hoje then 1 else 0 end),
			       sum(case when pr.dataFim >= :hoje and pr.dataFim <= :ate then 1 else 0 end)
			from Prazo pr join pr.processo p
			where pr.status = br.com.juridora.processo.dominio.modelo.StatusPrazo.PENDENTE
			  and p.status = br.com.juridora.processo.dominio.modelo.StatusProcesso.ATIVO
			""")
	List<Object[]> contarPrazosPendentes(LocalDate hoje, LocalDate ate);

	@Query("""
			select count(a) from Audiencia a join a.processo p
			where a.status = br.com.juridora.processo.dominio.modelo.StatusAudiencia.AGENDADA
			  and p.status = br.com.juridora.processo.dominio.modelo.StatusProcesso.ATIVO
			  and a.dataHora >= :de and a.dataHora < :ate
			""")
	long contarAudienciasAgendadas(Instant de, Instant ate);

	@Query("""
			select a from Audiencia a join fetch a.processo p
			where a.status = br.com.juridora.processo.dominio.modelo.StatusAudiencia.AGENDADA
			  and p.status = br.com.juridora.processo.dominio.modelo.StatusProcesso.ATIVO
			  and a.dataHora >= :de and a.dataHora < :ate
			order by a.dataHora, a.id
			""")
	List<Audiencia> audienciasAgendadas(Instant de, Instant ate, Limit limite);

}
