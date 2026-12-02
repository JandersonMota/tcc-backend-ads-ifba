package br.com.juridora.atividade.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.atividade.EquipeExcluidaEvent;
import br.com.juridora.atividade.dominio.modelo.Equipe;
import br.com.juridora.atividade.dominio.modelo.EquipeNaoEncontradaException;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import br.com.juridora.atividade.dominio.repositorio.EquipeRepositorio;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Exclui uma equipe de vez (HU28). Com atividade na fila (sem responsável), a exclusão é recusada:
 * a atividade ficaria sem ninguém. As demais atividades da equipe, que já têm responsável, só
 * perdem a equipe. A equipe fica travada ({@code FOR UPDATE}): nenhuma atividade entra na fila
 * dela durante a exclusão.
 */
@Service
public class ExcluirEquipeCasoDeUso {

	private final EquipeRepositorio equipes;

	private final AtividadeRepositorio atividades;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	ExcluirEquipeCasoDeUso(EquipeRepositorio equipes, AtividadeRepositorio atividades, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.equipes = equipes;
		this.atividades = atividades;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws EquipeNaoEncontradaException se não existir ou for de outro escritório
	 * @throws EquipeComAtividadesNaFilaException se houver atividade na fila da equipe
	 */
	@Transactional
	public void excluir(UUID id) {
		Equipe equipe = equipes.buscarParaAlterar(id).orElseThrow(EquipeNaoEncontradaException::new);
		if (atividades.possuiNaFilaDaEquipe(id)) {
			throw new EquipeComAtividadesNaFilaException();
		}
		int desvinculadas = atividades.desvincularEquipe(id);
		equipes.excluir(equipe);
		eventos.publishEvent(new EquipeExcluidaEvent(tenantContext.tenantAtual(), id, equipe.getNome(),
				equipe.getDescricao(), equipe.getMembroIds(), desvinculadas, tenantContext.usuarioAtual(),
				relogio.instant()));
	}

}
