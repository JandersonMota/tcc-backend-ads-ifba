package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link ContaPagar}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringContaPagarRepositorio extends JpaRepository<ContaPagar, UUID>, JpaSpecificationExecutor<ContaPagar> {

	/** {@code SELECT ... FOR UPDATE}. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from ContaPagar c where c.id = :id")
	Optional<ContaPagar> buscarComTravaDeEscrita(UUID id);

}
