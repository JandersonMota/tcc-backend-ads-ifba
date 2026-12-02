package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.CentroCusto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link CentroCusto}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringCentroCustoRepositorio extends JpaRepository<CentroCusto, UUID> {

	List<CentroCusto> findAllByOrderByNomeAscIdAsc();

	/** {@code SELECT ... FOR UPDATE}. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from CentroCusto c where c.id = :id")
	Optional<CentroCusto> buscarComTravaDeEscrita(UUID id);

	/** {@code SELECT ... FOR SHARE}: impede a exclusão, sem bloquear leituras. */
	@Lock(LockModeType.PESSIMISTIC_READ)
	@Query("select c from CentroCusto c where c.id = :id")
	Optional<CentroCusto> buscarComTravaDeLeitura(UUID id);

}
