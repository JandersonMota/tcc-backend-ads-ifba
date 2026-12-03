package br.com.juridora.notificacao.aplicacao;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.atividade.AtividadeApi;
import br.com.juridora.atividade.AtividadeComentadaEvent;
import br.com.juridora.atividade.AtividadeDelegadaEvent;
import br.com.juridora.atividade.EquipeResumo;
import br.com.juridora.identidade.IdentidadeApi;
import br.com.juridora.identidade.UsuarioResumo;
import br.com.juridora.notificacao.dominio.EntidadeNotificada;
import br.com.juridora.notificacao.dominio.Notificacao;
import br.com.juridora.notificacao.dominio.NotificacaoRepositorio;
import br.com.juridora.notificacao.dominio.TipoNotificacao;
import br.com.juridora.processo.DadosAudiencia;
import br.com.juridora.processo.DadosPrazo;
import br.com.juridora.processo.ProcessoApi;
import br.com.juridora.processo.ProcessoAudienciaAgendadaEvent;
import br.com.juridora.processo.ProcessoAudienciaAlteradaEvent;
import br.com.juridora.processo.ProcessoPrazoAlteradoEvent;
import br.com.juridora.processo.ProcessoPrazoRegistradoEvent;
import br.com.juridora.processo.ProcessoResumo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transforma os eventos de atividades e da agenda do processo em notificações (HU34, RN17; decisão
 * do autor em 03/12/2026). A notificação vai a quem precisa agir e nunca a quem fez a ação. Roda
 * no escritório do evento, depois do commit de quem o publicou.
 * <p>
 * O mesmo evento entregue de novo (Event Publication Registry) não duplica: a chave é destinatário,
 * tipo, registro, item e momento do evento ({@code uk_notificacao_evento}). Se a atividade ou o
 * processo já tiver sido excluído quando o evento chega, nada é gravado: a exclusão leva as
 * notificações deles ({@link #removerDaEntidade}).
 */
@Service
public class GerarNotificacoesServico {

	private final NotificacaoRepositorio notificacoes;

	private final AtividadeApi atividades;

	private final ProcessoApi processos;

	private final IdentidadeApi identidade;

	GerarNotificacoesServico(NotificacaoRepositorio notificacoes, AtividadeApi atividades, ProcessoApi processos,
			IdentidadeApi identidade) {
		this.notificacoes = notificacoes;
		this.atividades = atividades;
		this.processos = processos;
		this.identidade = identidade;
	}

	/**
	 * Delegada a um usuário: ele é notificado (RN17). Delegada só à equipe (fila, HU28): os membros
	 * ativos são notificados, para um deles assumir.
	 */
	@Transactional
	public void aoDelegarAtividade(AtividadeDelegadaEvent evento) {
		if (!atividades.existe(evento.atividadeId())) {
			return;
		}
		if (evento.responsavelId() != null) {
			notificar(List.of(evento.responsavelId()), evento.delegadoPor(), TipoNotificacao.ATIVIDADE_DELEGADA,
					MensagensDeNotificacao.atividadeDelegada(evento.titulo()), evento.atividadeId(), null,
					evento.ocorridoEm());
			return;
		}
		Optional<EquipeResumo> equipe = atividades.equipe(evento.equipeId());
		if (equipe.isEmpty()) {
			return;
		}
		List<UUID> ativos = identidade.usuarios(equipe.get().membroIds()).stream()
				.filter(UsuarioResumo::ativo)
				.map(UsuarioResumo::id)
				.toList();
		notificar(ativos, evento.delegadoPor(), TipoNotificacao.ATIVIDADE_NA_FILA_DA_EQUIPE,
				MensagensDeNotificacao.atividadeNaFila(equipe.get().nome(), evento.titulo()), evento.atividadeId(),
				null, evento.ocorridoEm());
	}

	/** O responsável pela atividade é notificado do comentário de outra pessoa (HU29). */
	@Transactional
	public void aoComentarAtividade(AtividadeComentadaEvent evento) {
		if (evento.responsavelId() == null || !atividades.existe(evento.atividadeId())) {
			return;
		}
		notificar(List.of(evento.responsavelId()), evento.autorId(), TipoNotificacao.ATIVIDADE_COMENTADA,
				MensagensDeNotificacao.atividadeComentada(evento.titulo(), evento.texto()), evento.atividadeId(),
				evento.comentarioId(), evento.ocorridoEm());
	}

	@Transactional
	public void aoRegistrarPrazo(ProcessoPrazoRegistradoEvent evento) {
		prazoAtribuido(evento.processoId(), evento.prazoId(), evento.dados(), evento.executadoPor(),
				evento.ocorridoEm());
	}

	/** Só quando o responsável muda: o novo é notificado. */
	@Transactional
	public void aoAlterarPrazo(ProcessoPrazoAlteradoEvent evento) {
		if (!Objects.equals(evento.anteriores().responsavelId(), evento.atuais().responsavelId())) {
			prazoAtribuido(evento.processoId(), evento.prazoId(), evento.atuais(), evento.executadoPor(),
					evento.ocorridoEm());
		}
	}

	@Transactional
	public void aoAgendarAudiencia(ProcessoAudienciaAgendadaEvent evento) {
		audiencia(TipoNotificacao.AUDIENCIA_ATRIBUIDA, evento.processoId(), evento.audienciaId(), evento.dados(),
				evento.executadoPor(), evento.ocorridoEm());
	}

	/**
	 * Responsável novo: ele é notificado da audiência. Mesmo responsável com outra data e hora: ele é
	 * notificado da redesignação.
	 */
	@Transactional
	public void aoAlterarAudiencia(ProcessoAudienciaAlteradaEvent evento) {
		DadosAudiencia antes = evento.anteriores();
		DadosAudiencia depois = evento.atuais();
		if (!Objects.equals(antes.responsavelId(), depois.responsavelId())) {
			audiencia(TipoNotificacao.AUDIENCIA_ATRIBUIDA, evento.processoId(), evento.audienciaId(), depois,
					evento.executadoPor(), evento.ocorridoEm());
		}
		else if (!Objects.equals(antes.dataHora(), depois.dataHora())) {
			audiencia(TipoNotificacao.AUDIENCIA_REDESIGNADA, evento.processoId(), evento.audienciaId(), depois,
					evento.executadoPor(), evento.ocorridoEm());
		}
	}

	/** A atividade ou o processo foi excluído: as notificações que apontam para ele saem junto. */
	@Transactional
	public void removerDaEntidade(EntidadeNotificada entidade, UUID entidadeId) {
		notificacoes.excluirDaEntidade(entidade, entidadeId);
	}

	/** O prazo ou a audiência foi removido: as notificações dele saem junto. */
	@Transactional
	public void removerDoItem(UUID itemId) {
		notificacoes.excluirDoItem(itemId);
	}

	private void prazoAtribuido(UUID processoId, UUID prazoId, DadosPrazo dados, UUID autor, Instant ocorridoEm) {
		UUID responsavel = uuid(dados.responsavelId());
		if (responsavel == null || responsavel.equals(autor)) {
			return;
		}
		processos.resumo(processoId).ifPresent(processo -> notificar(List.of(responsavel), autor,
				TipoNotificacao.PRAZO_ATRIBUIDO,
				MensagensDeNotificacao.prazoAtribuido(processo.numeroCnj(), dados.descricao(), dados.dataFim()),
				processoId, prazoId, ocorridoEm));
	}

	private void audiencia(TipoNotificacao tipo, UUID processoId, UUID audienciaId, DadosAudiencia dados, UUID autor,
			Instant ocorridoEm) {
		UUID responsavel = uuid(dados.responsavelId());
		if (responsavel == null || responsavel.equals(autor)) {
			return;
		}
		Optional<ProcessoResumo> processo = processos.resumo(processoId);
		if (processo.isEmpty()) {
			return;
		}
		String numero = processo.get().numeroCnj();
		String mensagem = tipo == TipoNotificacao.AUDIENCIA_REDESIGNADA
				? MensagensDeNotificacao.audienciaRedesignada(numero, dados.tipo(), dados.dataHora())
				: MensagensDeNotificacao.audienciaAtribuida(numero, dados.tipo(), dados.dataHora());
		notificar(List.of(responsavel), autor, tipo, mensagem, processoId, audienciaId, ocorridoEm);
	}

	private void notificar(Collection<UUID> destinatarios, UUID autor, TipoNotificacao tipo, String mensagem,
			UUID entidadeId, UUID itemId, Instant ocorridaEm) {
		Set<UUID> unicos = new LinkedHashSet<>(destinatarios);
		for (UUID destinatario : unicos) {
			if (destinatario == null || destinatario.equals(autor)
					|| notificacoes.existe(destinatario, tipo, entidadeId, itemId, ocorridaEm)) {
				continue;
			}
			notificacoes.adicionar(new Notificacao(destinatario, tipo, mensagem, entidadeId, itemId, ocorridaEm));
		}
	}

	private static UUID uuid(String texto) {
		return texto == null || texto.isBlank() ? null : UUID.fromString(texto);
	}

}
