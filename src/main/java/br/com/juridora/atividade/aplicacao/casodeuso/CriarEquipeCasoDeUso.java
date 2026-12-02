package br.com.juridora.atividade.aplicacao.casodeuso;

import java.time.Clock;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.atividade.EquipeCriadaEvent;
import br.com.juridora.atividade.aplicacao.consulta.ConsultarEquipesCasoDeUso;
import br.com.juridora.atividade.aplicacao.consulta.DadosDaEquipe;
import br.com.juridora.atividade.dominio.modelo.Equipe;
import br.com.juridora.atividade.dominio.repositorio.EquipeRepositorio;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cria uma equipe (HU28, RF21), com ou sem membros, todos usuários ativos do escritório. */
@Service
public class CriarEquipeCasoDeUso {

	private final EquipeRepositorio equipes;

	private final ConferenciaDosMembros conferencia;

	private final ConsultarEquipesCasoDeUso consultar;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	CriarEquipeCasoDeUso(EquipeRepositorio equipes, ConferenciaDosMembros conferencia,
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
	 * @param membroIds os membros; {@code null} = nenhum
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws MembroNaoVinculavelException se um membro não existir no escritório ou estiver desativado
	 * @throws br.com.juridora.atividade.dominio.modelo.NomeDeEquipeJaUsadoException se o nome já for de outra equipe
	 */
	@Transactional
	public DadosDaEquipe criar(String nome, String descricao, Set<UUID> membroIds) {
		Set<UUID> membros = membroIds == null ? Set.of() : membroIds;
		conferencia.conferirNovos(membros, Set.of());
		Equipe equipe = equipes.gravar(new Equipe(nome, descricao, membros));
		eventos.publishEvent(new EquipeCriadaEvent(tenantContext.tenantAtual(), equipe.getId(), equipe.getNome(),
				equipe.getDescricao(), equipe.getMembroIds(), tenantContext.usuarioAtual(), relogio.instant()));
		return consultar.dados(equipe);
	}

}
