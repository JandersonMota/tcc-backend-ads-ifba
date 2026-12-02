package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Categoria;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Categoria}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringCategoriaRepositorio extends JpaRepository<Categoria, UUID> {

	List<Categoria> findAllByOrderByNomeAscTipoAscIdAsc();

	List<Categoria> findAllByTipoOrderByNomeAscIdAsc(TipoCategoria tipo);

	/** {@code SELECT ... FOR UPDATE}. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Categoria c where c.id = :id")
	Optional<Categoria> buscarComTravaDeEscrita(UUID id);

	/** {@code SELECT ... FOR SHARE}: impede a exclusão, sem bloquear leituras. */
	@Lock(LockModeType.PESSIMISTIC_READ)
	@Query("select c from Categoria c where c.id = :id")
	Optional<Categoria> buscarComTravaDeLeitura(UUID id);

}
