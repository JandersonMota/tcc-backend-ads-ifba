package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Honorario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Honorario}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringHonorarioRepositorio extends JpaRepository<Honorario, UUID>, JpaSpecificationExecutor<Honorario> {

	boolean existsByClienteId(UUID clienteId);

	boolean existsByProcessoId(UUID processoId);

	/** {@code SELECT ... FOR UPDATE}. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select h from Honorario h where h.id = :id")
	Optional<Honorario> buscarComTravaDeEscrita(UUID id);

	boolean existsByContratoId(UUID contratoId);

	@Query("select coalesce(sum(h.valor), 0) from Honorario h where h.contratoId = :contratoId")
	BigDecimal somarDoContrato(UUID contratoId);

	@Query("select coalesce(sum(h.valor), 0) from Honorario h where h.contratoId = :contratoId and h.id <> :exceto")
	BigDecimal somarDoContratoExceto(UUID contratoId, UUID exceto);

	/** Linhas {@code [contratoId, soma]} dos contratos informados que têm honorário (HU31). */
	@Query("select h.contratoId, sum(h.valor) from Honorario h where h.contratoId in :contratoIds group by h.contratoId")
	List<Object[]> somarPorContrato(Collection<UUID> contratoIds);

}
