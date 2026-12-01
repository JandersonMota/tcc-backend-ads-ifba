package br.com.juridora.processo.adaptador.saida.persistencia;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Processo;
import jakarta.persistence.LockModeType;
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

}
