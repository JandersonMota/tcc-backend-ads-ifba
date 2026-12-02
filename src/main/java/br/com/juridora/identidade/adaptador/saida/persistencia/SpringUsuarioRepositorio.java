package br.com.juridora.identidade.adaptador.saida.persistencia;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.identidade.dominio.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Usuario}; filtrado pelo tenant da sessão ({@code @TenantId}). */
interface SpringUsuarioRepositorio extends JpaRepository<Usuario, UUID> {

	long countByAtivoTrue();

	boolean existsByGrupoId(UUID grupoId);

	/** {@code SELECT ... FOR UPDATE}. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select u from Usuario u where u.id = :id")
	Optional<Usuario> buscarComTravaDeEscrita(UUID id);

}
