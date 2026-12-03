package br.com.juridora.notificacao.dominio;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Porta de persistência das notificações (HU34). Tudo roda no escritório da execução (tenant do
 * token e RLS), exceto {@link #removerLidasHaMaisDe(int)}, que limpa todos os escritórios.
 */
public interface NotificacaoRepositorio {

	Notificacao adicionar(Notificacao notificacao);

	/** A notificação deste evento já foi gravada (o mesmo evento entregue de novo)? */
	boolean existe(UUID destinatarioId, TipoNotificacao tipo, UUID entidadeId, UUID itemId, Instant ocorridaEm);

	/** A notificação, se for do destinatário. */
	Optional<Notificacao> buscar(UUID id, UUID destinatarioId);

	/**
	 * As notificações do destinatário, da mais recente para a mais antiga (a ordem pedida é ignorada).
	 *
	 * @param lida {@code null} para todas
	 */
	Page<Notificacao> listar(UUID destinatarioId, Boolean lida, Pageable pagina);

	long contarNaoLidas(UUID destinatarioId);

	/** @return quantas estavam não lidas */
	int marcarTodasComoLidas(UUID destinatarioId, Instant agora);

	void excluir(Notificacao notificacao);

	/** Apaga as notificações que apontam para a atividade ou o processo excluído. */
	int excluirDaEntidade(EntidadeNotificada entidade, UUID entidadeId);

	/** Apaga as notificações do prazo ou da audiência removidos. */
	int excluirDoItem(UUID itemId);

	/** Apaga, em todos os escritórios, as lidas há mais de {@code dias} (no mínimo 30, pelo banco). */
	int removerLidasHaMaisDe(int dias);

}
