package br.com.juridora.atividade.aplicacao.casodeuso;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import br.com.juridora.atividade.AtividadeDelegadaEvent;
import br.com.juridora.atividade.aplicacao.consulta.DadosDaAtividade;
import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.AtividadeNaoEncontradaException;
import br.com.juridora.atividade.dominio.modelo.Equipe;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import br.com.juridora.atividade.dominio.repositorio.EquipeRepositorio;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.identidade.IdentidadeApi;
import br.com.juridora.identidade.UsuarioResumo;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Delega uma atividade a um usuário (HU19, RF19), a uma equipe ou a um membro dela (HU28, RF21).
 * A permissão {@code ATIVIDADE_DELEGAR} é exigida na rota (RN16); por padrão a têm Proprietário,
 * Gerente e Advogado (Matriz de Permissões).
 * <ul>
 *   <li>só o usuário: qualquer usuário ativo do escritório, de qualquer grupo; a atividade sai da equipe;</li>
 *   <li>só a equipe: uma equipe do escritório com algum membro ativo; a atividade vai para a fila
 *       dela, sem responsável, até um membro assumi-la;</li>
 *   <li>os dois: o usuário, ativo e membro da equipe, é o responsável dentro dela.</li>
 * </ul>
 * Delegar ao que já está não é erro e não gera evento.
 */
@Service
public class DelegarAtividadeCasoDeUso {

	private final AtividadeRepositorio atividades;

	private final EquipeRepositorio equipes;

	private final IdentidadeApi identidadeApi;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	DelegarAtividadeCasoDeUso(AtividadeRepositorio atividades, EquipeRepositorio equipes, IdentidadeApi identidadeApi,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.atividades = atividades;
		this.equipes = equipes;
		this.identidadeApi = identidadeApi;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/** Delega a um usuário, sem equipe (HU19). */
	@Transactional
	public DadosDaAtividade delegar(UUID atividadeId, UUID responsavelId) {
		return delegar(atividadeId, responsavelId, null);
	}

	/**
	 * @param responsavelId o novo responsável; {@code null} com a equipe = fila da equipe
	 * @param equipeId      a equipe; {@code null} = sem equipe
	 * @throws AtividadeNaoEncontradaException se a atividade não existir ou for de outro escritório
	 * @throws ResponsavelNaoDelegavelException se o usuário não existir no escritório ou estiver desativado
	 * @throws EquipeNaoDelegavelException se a equipe não existir no escritório ou não tiver membro ativo
	 * @throws ResponsavelForaDaEquipeException se o usuário não for membro da equipe
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se nenhum dos dois for informado
	 * @throws br.com.juridora.atividade.dominio.modelo.AtividadeFinalizadaException se a atividade estiver concluída ou cancelada
	 */
	@Transactional
	public DadosDaAtividade delegar(UUID atividadeId, UUID responsavelId, UUID equipeId) {
		Atividade atividade = atividades.buscarParaAlterar(atividadeId)
				.orElseThrow(AtividadeNaoEncontradaException::new);
		UUID responsavelAnterior = atividade.getResponsavelId();
		UUID equipeAnterior = atividade.getEquipeId();
		if (responsavelId != null && !responsavelId.equals(responsavelAnterior)) {
			conferirResponsavel(responsavelId);
		}
		if (equipeId != null) {
			conferirEquipe(equipeId, responsavelId);
		}
		if (atividade.delegar(responsavelId, equipeId)) {
			atividade = atividades.gravar(atividade);
			eventos.publishEvent(new AtividadeDelegadaEvent(tenantContext.tenantAtual(), atividadeId,
					atividade.getTitulo(), responsavelAnterior, responsavelId, equipeAnterior, equipeId,
					tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDaAtividade.de(atividade);
	}

	private void conferirResponsavel(UUID responsavelId) {
		List<UsuarioResumo> encontrados = identidadeApi.usuarios(List.of(responsavelId));
		if (encontrados.isEmpty()) {
			throw ResponsavelNaoDelegavelException.inexistente(responsavelId);
		}
		if (!encontrados.getFirst().ativo()) {
			throw ResponsavelNaoDelegavelException.desativado(responsavelId);
		}
	}

	/** Trava a equipe ({@code FOR SHARE}): não é excluída nem muda de membros até o fim da delegação. */
	private void conferirEquipe(UUID equipeId, UUID responsavelId) {
		Equipe equipe = equipes.buscarParaVincular(equipeId)
				.orElseThrow(() -> EquipeNaoDelegavelException.inexistente(equipeId));
		if (responsavelId != null) {
			if (!equipe.ehMembro(responsavelId)) {
				throw new ResponsavelForaDaEquipeException(responsavelId, equipeId);
			}
			return;
		}
		boolean algumAtivo = !equipe.getMembroIds().isEmpty()
				&& identidadeApi.usuarios(equipe.getMembroIds()).stream().anyMatch(UsuarioResumo::ativo);
		if (!algumAtivo) {
			throw EquipeNaoDelegavelException.semMembrosAtivos(equipeId);
		}
	}

}
