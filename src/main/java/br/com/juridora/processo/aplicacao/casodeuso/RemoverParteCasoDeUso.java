package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.ProcessoParteRemovidaEvent;
import br.com.juridora.processo.dominio.modelo.Parte;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Retira uma parte do processo de vez (HU15). */
@Service
public class RemoverParteCasoDeUso {

	private final ProcessoRepositorio processos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	RemoverParteCasoDeUso(ProcessoRepositorio processos, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.processos = processos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws br.com.juridora.processo.dominio.modelo.ParteNaoEncontradaException se a parte não for do processo
	 */
	@Transactional
	public void remover(UUID processoId, UUID parteId) {
		Processo processo = processos.buscarParaAlterar(processoId).orElseThrow(ProcessoNaoEncontradoException::new);
		Parte parte = processo.removerParte(parteId);
		processos.atualizar(processo);
		eventos.publishEvent(new ProcessoParteRemovidaEvent(tenantContext.tenantAtual(), processoId, parteId,
				Retratos.dadosParte(parte), tenantContext.usuarioAtual(), relogio.instant()));
	}

}
