package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link ContaReceber}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringContaReceberRepositorio
		extends JpaRepository<ContaReceber, UUID>, JpaSpecificationExecutor<ContaReceber> {

	boolean existsByClienteId(UUID clienteId);

	boolean existsByHonorarioId(UUID honorarioId);

	/** {@code SELECT ... FOR UPDATE}. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from ContaReceber c where c.id = :id")
	Optional<ContaReceber> buscarComTravaDeEscrita(UUID id);

	@Query("""
			select coalesce(sum(c.valor), 0) from ContaReceber c
			where c.honorarioId = :honorarioId
			  and c.status <> br.com.juridora.financeiro.dominio.modelo.StatusConta.CANCELADA""")
	BigDecimal somarDoHonorario(UUID honorarioId);

	@Query("""
			select coalesce(sum(c.valor), 0) from ContaReceber c
			where c.honorarioId = :honorarioId and c.id <> :exceto
			  and c.status <> br.com.juridora.financeiro.dominio.modelo.StatusConta.CANCELADA""")
	BigDecimal somarDoHonorarioExceto(UUID honorarioId, UUID exceto);

}
