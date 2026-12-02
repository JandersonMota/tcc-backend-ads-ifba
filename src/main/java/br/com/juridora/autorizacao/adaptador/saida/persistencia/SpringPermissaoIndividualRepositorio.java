package br.com.juridora.autorizacao.adaptador.saida.persistencia;

import java.util.List;
import java.util.UUID;

import br.com.juridora.autorizacao.dominio.modelo.PermissaoIndividual;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link PermissaoIndividual}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringPermissaoIndividualRepositorio extends JpaRepository<PermissaoIndividual, UUID> {

	List<PermissaoIndividual> findByUsuarioId(UUID usuarioId);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("delete from PermissaoIndividual p where p.usuarioId = :usuarioId")
	int removerDoUsuario(UUID usuarioId);

}
