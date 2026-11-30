package br.com.juridora.atividade.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.atividade.AtividadeExcluidaEvent;
import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.AtividadeNaoEncontradaException;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Exclui uma atividade de vez (HU18); a auditoria guarda o que ela tinha. */
@Service
public class ExcluirAtividadeCasoDeUso {

	private final AtividadeRepositorio atividades;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	ExcluirAtividadeCasoDeUso(AtividadeRepositorio atividades, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.atividades = atividades;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/** @throws AtividadeNaoEncontradaException se não existir ou for de outro escritório */
	@Transactional
	public void excluir(UUID id) {
		Atividade atividade = atividades.buscar(id).orElseThrow(AtividadeNaoEncontradaException::new);
		atividades.excluir(atividade);
		eventos.publishEvent(new AtividadeExcluidaEvent(tenantContext.tenantAtual(), id, Retratos.dados(atividade),
				tenantContext.usuarioAtual(), relogio.instant()));
	}

}
