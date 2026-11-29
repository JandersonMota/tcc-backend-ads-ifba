package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.ProcessoExcluidoEvent;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Exclui um processo de vez, em qualquer status, e libera o número e a vaga no plano (HU14, RN09). */
@Service
public class ExcluirProcessoCasoDeUso {

	private final ProcessoRepositorio processos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	ExcluirProcessoCasoDeUso(ProcessoRepositorio processos, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.processos = processos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/** @throws ProcessoNaoEncontradoException se não existir ou for de outro escritório */
	@Transactional
	public void excluir(UUID id) {
		Processo processo = processos.buscar(id).orElseThrow(ProcessoNaoEncontradoException::new);
		processos.excluir(processo);
		eventos.publishEvent(new ProcessoExcluidoEvent(tenantContext.tenantAtual(), id,
				processo.getNumeroCnj().formatado(), tenantContext.usuarioAtual(), relogio.instant()));
	}

}
