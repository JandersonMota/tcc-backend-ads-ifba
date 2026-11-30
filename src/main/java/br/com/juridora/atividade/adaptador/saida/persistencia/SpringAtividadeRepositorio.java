package br.com.juridora.atividade.adaptador.saida.persistencia;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.Atividade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Atividade}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringAtividadeRepositorio extends JpaRepository<Atividade, UUID>, JpaSpecificationExecutor<Atividade> {

	@Modifying(clearAutomatically = true)
	@Query("update Atividade a set a.clienteId = null, a.updatedAt = :agora where a.clienteId = :clienteId")
	int desvincularCliente(UUID clienteId, Instant agora);

	@Modifying(clearAutomatically = true)
	@Query("update Atividade a set a.processoId = null, a.updatedAt = :agora where a.processoId = :processoId")
	int desvincularProcesso(UUID processoId, Instant agora);

}
