package br.com.juridora.financeiro.adaptador.saida.persistencia;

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

}
