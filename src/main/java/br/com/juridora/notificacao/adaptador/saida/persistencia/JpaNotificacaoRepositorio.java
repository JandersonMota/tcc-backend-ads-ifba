package br.com.juridora.notificacao.adaptador.saida.persistencia;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.notificacao.dominio.EntidadeNotificada;
import br.com.juridora.notificacao.dominio.Notificacao;
import br.com.juridora.notificacao.dominio.NotificacaoRepositorio;
import br.com.juridora.notificacao.dominio.TipoNotificacao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Implementação JPA da porta {@link NotificacaoRepositorio}. A limpeza das lidas antigas roda sem
 * tenant, fora de transação, pela função {@code remover_notificacoes_lidas} ({@code SECURITY
 * DEFINER}, V27), como a limpeza dos tokens revogados (HU07).
 */
@Repository
class JpaNotificacaoRepositorio implements NotificacaoRepositorio {

	private static final String REMOVER_LIDAS = "select remover_notificacoes_lidas(:dias)";

	private final SpringNotificacaoRepositorio spring;

	private final JdbcClient jdbc;

	JpaNotificacaoRepositorio(SpringNotificacaoRepositorio spring, JdbcClient jdbc) {
		this.spring = spring;
		this.jdbc = jdbc;
	}

	@Override
	public Notificacao adicionar(Notificacao notificacao) {
		return spring.save(notificacao);
	}

	@Override
	public boolean existe(UUID destinatarioId, TipoNotificacao tipo, UUID entidadeId, UUID itemId,
			Instant ocorridaEm) {
		return spring.existsByDestinatarioIdAndTipoAndEntidadeIdAndItemIdAndOcorridaEm(destinatarioId, tipo,
				entidadeId, itemId, ocorridaEm);
	}

	@Override
	public Optional<Notificacao> buscar(UUID id, UUID destinatarioId) {
		return spring.findByIdAndDestinatarioId(id, destinatarioId);
	}

	@Override
	public Page<Notificacao> listar(UUID destinatarioId, Boolean lida, Pageable pagina) {
		// A ordem é sempre a da mais recente: o sort pedido é ignorado.
		Pageable semOrdem = PageRequest.of(pagina.getPageNumber(), pagina.getPageSize());
		if (lida == null) {
			return spring.listar(destinatarioId, semOrdem);
		}
		return lida ? spring.listarLidas(destinatarioId, semOrdem) : spring.listarNaoLidas(destinatarioId, semOrdem);
	}

	@Override
	public long contarNaoLidas(UUID destinatarioId) {
		return spring.countByDestinatarioIdAndLidaEmIsNull(destinatarioId);
	}

	@Override
	public int marcarTodasComoLidas(UUID destinatarioId, Instant agora) {
		return spring.marcarTodasComoLidas(destinatarioId, agora);
	}

	@Override
	public void excluir(Notificacao notificacao) {
		spring.delete(notificacao);
	}

	@Override
	public int excluirDaEntidade(EntidadeNotificada entidade, UUID entidadeId) {
		return spring.excluirDaEntidade(entidade, entidadeId);
	}

	@Override
	public int excluirDoItem(UUID itemId) {
		return spring.excluirDoItem(itemId);
	}

	@Override
	public int removerLidasHaMaisDe(int dias) {
		return jdbc.sql(REMOVER_LIDAS).param("dias", dias).query(Integer.class).single();
	}

}
