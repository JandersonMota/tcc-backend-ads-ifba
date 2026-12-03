package br.com.juridora.portabilidade.adaptador.saida.persistencia;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.portabilidade.dominio.SolicitacaoDePortabilidade;
import br.com.juridora.portabilidade.dominio.StatusSolicitacao;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link SolicitacaoDePortabilidade}; filtrado pelo tenant ({@code @TenantId}) e pelo RLS. */
interface SpringSolicitacaoRepositorio extends JpaRepository<SolicitacaoDePortabilidade, UUID> {

	boolean existsByStatusIn(Collection<StatusSolicitacao> status);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from SolicitacaoDePortabilidade s where s.id = :id")
	Optional<SolicitacaoDePortabilidade> buscarParaAlterar(UUID id);

	@Query(value = "select s from SolicitacaoDePortabilidade s order by s.createdAt desc, s.id desc",
			countQuery = "select count(s) from SolicitacaoDePortabilidade s")
	Page<SolicitacaoDePortabilidade> listar(Pageable pagina);

}
