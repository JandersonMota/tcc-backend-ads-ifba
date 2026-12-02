package br.com.juridora.atividade.adaptador.saida.persistencia;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.ComentarioAtividade;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data de {@link ComentarioAtividade}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringComentarioRepositorio extends JpaRepository<ComentarioAtividade, UUID> {

	Optional<ComentarioAtividade> findByIdAndAtividadeId(UUID id, UUID atividadeId);

	Page<ComentarioAtividade> findByAtividadeIdOrderByCreatedAtAscIdAsc(UUID atividadeId, Pageable pagina);

}
