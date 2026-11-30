package br.com.juridora.atividade.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.atividade.AtividadeStatusAlteradoEvent;
import br.com.juridora.atividade.aplicacao.consulta.DadosDaAtividade;
import br.com.juridora.atividade.dominio.modelo.AcaoDeStatus;
import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.AtividadeNaoEncontradaException;
import br.com.juridora.atividade.dominio.modelo.StatusAtividade;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Muda o status de uma atividade (HU20, RF20) pelo fluxo da RN15. Quem pode é o responsável ou
 * quem tem {@code ATIVIDADE_EDITAR} (decisão do autor em 29/11/2026), conferido na rota. Ação que
 * não muda nada não grava nem gera evento.
 */
@Service
public class MudarStatusDaAtividadeCasoDeUso {

	private final AtividadeRepositorio atividades;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	MudarStatusDaAtividadeCasoDeUso(AtividadeRepositorio atividades, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.atividades = atividades;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws AtividadeNaoEncontradaException se não existir ou for de outro escritório
	 * @throws br.com.juridora.atividade.dominio.modelo.TransicaoDeStatusInvalidaException se a ação não valer para o status atual
	 */
	@Transactional
	public DadosDaAtividade aplicar(UUID id, AcaoDeStatus acao) {
		Atividade atividade = atividades.buscar(id).orElseThrow(AtividadeNaoEncontradaException::new);
		StatusAtividade anterior = atividade.getStatus();
		if (atividade.aplicar(acao)) {
			atividade = atividades.gravar(atividade);
			eventos.publishEvent(new AtividadeStatusAlteradoEvent(tenantContext.tenantAtual(), id, acao.verbo(),
					anterior.name(), atividade.getStatus().name(), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDaAtividade.de(atividade);
	}

}
