package br.com.juridora.atividade.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.atividade.AtividadeComentadaEvent;
import br.com.juridora.atividade.aplicacao.consulta.DadosDoComentario;
import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.AtividadeNaoEncontradaException;
import br.com.juridora.atividade.dominio.modelo.ComentarioAtividade;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import br.com.juridora.atividade.dominio.repositorio.ComentarioRepositorio;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Comenta uma atividade (HU29, RF22). Basta ver a atividade ({@code ATIVIDADE_VISUALIZAR}, na
 * rota), em qualquer status (decisão do autor em 02/12/2026). A atividade fica travada
 * ({@code FOR UPDATE}): não é excluída enquanto o comentário entra.
 */
@Service
public class ComentarAtividadeCasoDeUso {

	private final AtividadeRepositorio atividades;

	private final ComentarioRepositorio comentarios;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	ComentarAtividadeCasoDeUso(AtividadeRepositorio atividades, ComentarioRepositorio comentarios,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.atividades = atividades;
		this.comentarios = comentarios;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws AtividadeNaoEncontradaException se a atividade não existir ou for de outro escritório
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se o texto for vazio ou longo demais
	 */
	@Transactional
	public DadosDoComentario comentar(UUID atividadeId, String texto) {
		Atividade atividade = atividades.buscarParaAlterar(atividadeId)
				.orElseThrow(AtividadeNaoEncontradaException::new);
		ComentarioAtividade comentario = comentarios.adicionar(atividade.comentar(texto));
		eventos.publishEvent(new AtividadeComentadaEvent(tenantContext.tenantAtual(), atividadeId,
				atividade.getTitulo(), comentario.getId(), comentario.getTexto(), tenantContext.usuarioAtual(),
				atividade.getResponsavelId(), relogio.instant()));
		return DadosDoComentario.de(comentario);
	}

}
