package br.com.juridora.cliente.adaptador.saida.persistencia;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.cliente.dominio.Cliente;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Cliente}; filtrado pelo tenant da sessão ({@code @TenantId}). */
interface SpringClienteRepositorio extends JpaRepository<Cliente, UUID>, JpaSpecificationExecutor<Cliente> {

	/** {@code SELECT ... FOR UPDATE}. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Cliente c where c.id = :id")
	Optional<Cliente> buscarComTravaDeEscrita(UUID id);

	/** {@code SELECT ... FOR SHARE}: impede a exclusão, mas não bloqueia outras leituras. */
	@Lock(LockModeType.PESSIMISTIC_READ)
	@Query("select c from Cliente c where c.id = :id")
	Optional<Cliente> buscarComTravaDeLeitura(UUID id);

	long countByAtivoTrue();

}
