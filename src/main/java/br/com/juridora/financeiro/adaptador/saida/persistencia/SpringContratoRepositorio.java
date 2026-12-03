package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Contrato;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Contrato}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringContratoRepositorio extends JpaRepository<Contrato, UUID>, JpaSpecificationExecutor<Contrato> {

	boolean existsByClienteId(UUID clienteId);

	boolean existsByProcessoId(UUID processoId);

	/** {@code SELECT ... FOR UPDATE}. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Contrato c where c.id = :id")
	Optional<Contrato> buscarComTravaDeEscrita(UUID id);

	/** {@code SELECT ... FOR SHARE}: impede a exclusão, mas não bloqueia outras leituras. */
	@Lock(LockModeType.PESSIMISTIC_READ)
	@Query("select c from Contrato c where c.id = :id")
	Optional<Contrato> buscarComTravaDeLeitura(UUID id);

}
