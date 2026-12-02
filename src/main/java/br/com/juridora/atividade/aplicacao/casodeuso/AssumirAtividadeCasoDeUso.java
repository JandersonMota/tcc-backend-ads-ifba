package br.com.juridora.atividade.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.atividade.AtividadeAssumidaEvent;
import br.com.juridora.atividade.aplicacao.consulta.DadosDaAtividade;
import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.AtividadeNaoEncontradaException;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import br.com.juridora.atividade.dominio.repositorio.EquipeRepositorio;
import br.com.juridora.compartilhado.excecao.AcessoNegadoException;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Um membro da equipe assume a atividade que está na fila dela (HU28) e passa a ser o responsável.
 * Não exige {@code ATIVIDADE_DELEGAR}: basta ver as atividades e ser membro (quem não é recebe
 * 403). A atividade fica travada ({@code FOR UPDATE}), para dois membros não a assumirem juntos.
 */
@Service
public class AssumirAtividadeCasoDeUso {

	private final AtividadeRepositorio atividades;

	private final EquipeRepositorio equipes;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	AssumirAtividadeCasoDeUso(AtividadeRepositorio atividades, EquipeRepositorio equipes, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.atividades = atividades;
		this.equipes = equipes;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws AtividadeNaoEncontradaException se a atividade não existir ou for de outro escritório
	 * @throws AcessoNegadoException se o usuário não for membro da equipe da atividade
	 * @throws br.com.juridora.atividade.dominio.modelo.AtividadeNaoAssumivelException se não for de equipe ou já tiver responsável
	 * @throws br.com.juridora.atividade.dominio.modelo.AtividadeFinalizadaException se estiver concluída ou cancelada
	 */
	@Transactional
	public DadosDaAtividade assumir(UUID atividadeId) {
		UUID usuario = tenantContext.usuarioAtual();
		Atividade atividade = atividades.buscarParaAlterar(atividadeId)
				.orElseThrow(AtividadeNaoEncontradaException::new);
		if (atividade.getEquipeId() != null && !ehMembro(atividade.getEquipeId(), usuario)) {
			throw new AcessoNegadoException("Só os membros da equipe assumem a atividade.");
		}
		if (atividade.assumir(usuario)) {
			atividade = atividades.gravar(atividade);
			eventos.publishEvent(new AtividadeAssumidaEvent(tenantContext.tenantAtual(), atividadeId,
					atividade.getTitulo(), atividade.getEquipeId(), usuario, relogio.instant()));
		}
		return DadosDaAtividade.de(atividade);
	}

	private boolean ehMembro(UUID equipeId, UUID usuario) {
		return equipes.buscar(equipeId).map(equipe -> equipe.ehMembro(usuario)).orElse(false);
	}

}
