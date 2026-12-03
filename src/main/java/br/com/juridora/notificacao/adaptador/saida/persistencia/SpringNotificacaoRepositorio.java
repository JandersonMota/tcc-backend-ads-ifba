package br.com.juridora.notificacao.adaptador.saida.persistencia;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.notificacao.dominio.EntidadeNotificada;
import br.com.juridora.notificacao.dominio.Notificacao;
import br.com.juridora.notificacao.dominio.TipoNotificacao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Notificacao}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringNotificacaoRepositorio extends JpaRepository<Notificacao, UUID> {

	/** Com {@code itemId} nulo, o Spring Data compara com {@code is null}. */
	boolean existsByDestinatarioIdAndTipoAndEntidadeIdAndItemIdAndOcorridaEm(UUID destinatarioId,
			TipoNotificacao tipo, UUID entidadeId, UUID itemId, Instant ocorridaEm);

	Optional<Notificacao> findByIdAndDestinatarioId(UUID id, UUID destinatarioId);

	@Query(value = "select n from Notificacao n where n.destinatarioId = :destinatarioId "
			+ "order by n.ocorridaEm desc, n.id desc",
			countQuery = "select count(n) from Notificacao n where n.destinatarioId = :destinatarioId")
	Page<Notificacao> listar(UUID destinatarioId, Pageable pagina);

	@Query(value = "select n from Notificacao n where n.destinatarioId = :destinatarioId and n.lidaEm is null "
			+ "order by n.ocorridaEm desc, n.id desc",
			countQuery = "select count(n) from Notificacao n where n.destinatarioId = :destinatarioId "
					+ "and n.lidaEm is null")
	Page<Notificacao> listarNaoLidas(UUID destinatarioId, Pageable pagina);

	@Query(value = "select n from Notificacao n where n.destinatarioId = :destinatarioId and n.lidaEm is not null "
			+ "order by n.ocorridaEm desc, n.id desc",
			countQuery = "select count(n) from Notificacao n where n.destinatarioId = :destinatarioId "
					+ "and n.lidaEm is not null")
	Page<Notificacao> listarLidas(UUID destinatarioId, Pageable pagina);

	long countByDestinatarioIdAndLidaEmIsNull(UUID destinatarioId);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update Notificacao n set n.lidaEm = :agora, n.updatedAt = :agora "
			+ "where n.destinatarioId = :destinatarioId and n.lidaEm is null")
	int marcarTodasComoLidas(UUID destinatarioId, Instant agora);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from Notificacao n where n.entidade = :entidade and n.entidadeId = :entidadeId")
	int excluirDaEntidade(EntidadeNotificada entidade, UUID entidadeId);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from Notificacao n where n.itemId = :itemId")
	int excluirDoItem(UUID itemId);

}
