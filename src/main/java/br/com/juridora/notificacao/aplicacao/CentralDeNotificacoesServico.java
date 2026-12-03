package br.com.juridora.notificacao.aplicacao;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.notificacao.dominio.Notificacao;
import br.com.juridora.notificacao.dominio.NotificacaoNaoEncontradaException;
import br.com.juridora.notificacao.dominio.NotificacaoRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A central de notificações do usuário do token (HU34, RF37): ele vê, marca como lida e exclui só
 * as suas; a de outro usuário ou escritório responde 404. Sem permissão própria e sem auditoria
 * (ler e limpar a própria central não altera dados do escritório). Decisão do autor em 03/12/2026:
 * as lidas há mais de 90 dias são apagadas por uma rotina agendada.
 */
@Service
public class CentralDeNotificacoesServico {

	private static final Logger log = LoggerFactory.getLogger(CentralDeNotificacoesServico.class);

	private final NotificacaoRepositorio notificacoes;

	private final TenantContext tenantContext;

	private final Clock relogio;

	CentralDeNotificacoesServico(NotificacaoRepositorio notificacoes, TenantContext tenantContext, Clock relogio) {
		this.notificacoes = notificacoes;
		this.tenantContext = tenantContext;
		this.relogio = relogio;
	}

	/** @param lida {@code null} para todas */
	@Transactional(readOnly = true)
	public Page<DadosDaNotificacao> listar(Boolean lida, Pageable pagina) {
		return notificacoes.listar(tenantContext.usuarioAtual(), lida, pagina).map(DadosDaNotificacao::de);
	}

	/** @throws NotificacaoNaoEncontradaException se não for do usuário */
	@Transactional(readOnly = true)
	public DadosDaNotificacao buscar(UUID id) {
		return DadosDaNotificacao.de(daUsuario(id));
	}

	@Transactional(readOnly = true)
	public long contarNaoLidas() {
		return notificacoes.contarNaoLidas(tenantContext.usuarioAtual());
	}

	/**
	 * Já lida continua com a data da primeira leitura.
	 *
	 * @throws NotificacaoNaoEncontradaException se não for do usuário
	 */
	@Transactional
	public DadosDaNotificacao marcarComoLida(UUID id) {
		Notificacao notificacao = daUsuario(id);
		notificacao.marcarComoLida(agora());
		return DadosDaNotificacao.de(notificacao);
	}

	/** @return quantas estavam não lidas */
	@Transactional
	public int marcarTodasComoLidas() {
		return notificacoes.marcarTodasComoLidas(tenantContext.usuarioAtual(), agora());
	}

	/** @throws NotificacaoNaoEncontradaException se não for do usuário */
	@Transactional
	public void excluir(UUID id) {
		notificacoes.excluir(daUsuario(id));
	}

	/** Apaga as lidas há mais de {@code dias}, de todos os escritórios (rotina agendada, sem tenant). */
	public void removerLidasAntigas(int dias) {
		int removidas = notificacoes.removerLidasHaMaisDe(dias);
		if (removidas > 0) {
			log.debug("{} notificações lidas há mais de {} dias removidas", removidas, dias);
		}
	}

	/** Na precisão do banco (microssegundos): a resposta mostra o mesmo que a consulta depois. */
	private Instant agora() {
		return relogio.instant().truncatedTo(ChronoUnit.MICROS);
	}

	private Notificacao daUsuario(UUID id) {
		return notificacoes.buscar(id, tenantContext.usuarioAtual())
				.orElseThrow(NotificacaoNaoEncontradaException::new);
	}

}
