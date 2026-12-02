package br.com.juridora.atividade.aplicacao.casodeuso;

import java.time.Clock;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.atividade.EquipeAlteradaEvent;
import br.com.juridora.atividade.EquipeMembrosAlteradosEvent;
import br.com.juridora.atividade.aplicacao.consulta.ConsultarEquipesCasoDeUso;
import br.com.juridora.atividade.aplicacao.consulta.DadosDaEquipe;
import br.com.juridora.atividade.dominio.modelo.Equipe;
import br.com.juridora.atividade.dominio.modelo.EquipeNaoEncontradaException;
import br.com.juridora.atividade.dominio.repositorio.EquipeRepositorio;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Altera uma equipe (HU28): o nome e a descrição, ou o conjunto inteiro de membros. A equipe fica
 * travada ({@code FOR UPDATE}) até o fim. Quem sai da equipe continua responsável pelas
 * atividades que já assumiu. Só publica evento quando algo mudou.
 */
@Service
public class AlterarEquipeCasoDeUso {

	private final EquipeRepositorio equipes;

	private final ConferenciaDosMembros conferencia;

	private final ConsultarEquipesCasoDeUso consultar;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	AlterarEquipeCasoDeUso(EquipeRepositorio equipes, ConferenciaDosMembros conferencia,
			ConsultarEquipesCasoDeUso consultar, TenantContext tenantContext, ApplicationEventPublisher eventos,
			Clock relogio) {
		this.equipes = equipes;
		this.conferencia = conferencia;
		this.consultar = consultar;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws EquipeNaoEncontradaException se não existir ou for de outro escritório
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws br.com.juridora.atividade.dominio.modelo.NomeDeEquipeJaUsadoException se o nome já for de outra equipe
	 */
	@Transactional
	public DadosDaEquipe alterar(UUID id, String nome, String descricao) {
		Equipe equipe = equipes.buscarParaAlterar(id).orElseThrow(EquipeNaoEncontradaException::new);
		String nomeAnterior = equipe.getNome();
		String descricaoAnterior = equipe.getDescricao();
		if (equipe.alterar(nome, descricao)) {
			equipe = equipes.gravar(equipe);
			eventos.publishEvent(new EquipeAlteradaEvent(tenantContext.tenantAtual(), id, nomeAnterior,
					descricaoAnterior, equipe.getNome(), equipe.getDescricao(), tenantContext.usuarioAtual(),
					relogio.instant()));
		}
		return consultar.dados(equipe);
	}

	/**
	 * Substitui os membros; {@code []} retira todos.
	 *
	 * @throws EquipeNaoEncontradaException se não existir ou for de outro escritório
	 * @throws MembroNaoVinculavelException se um membro novo não existir no escritório ou estiver desativado
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se a lista for nula ou passar do máximo
	 */
	@Transactional
	public DadosDaEquipe definirMembros(UUID id, Set<UUID> membroIds) {
		Equipe equipe = equipes.buscarParaAlterar(id).orElseThrow(EquipeNaoEncontradaException::new);
		Set<UUID> anteriores = equipe.getMembroIds();
		conferencia.conferirNovos(membroIds, anteriores);
		if (equipe.definirMembros(membroIds)) {
			equipe = equipes.gravar(equipe);
			eventos.publishEvent(new EquipeMembrosAlteradosEvent(tenantContext.tenantAtual(), id, anteriores,
					equipe.getMembroIds(), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return consultar.dados(equipe);
	}

}
