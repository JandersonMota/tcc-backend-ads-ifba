package br.com.juridora.processo.adaptador.saida.persistencia;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Movimentacao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data de {@link Movimentacao}; filtrado pelo tenant da sessão ({@code @TenantId}). */
interface SpringMovimentacaoRepositorio extends JpaRepository<Movimentacao, UUID> {

	Optional<Movimentacao> findByProcessoIdAndId(UUID processoId, UUID id);

	Page<Movimentacao> findByProcessoId(UUID processoId, Pageable pagina);

}
