package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.ProcessoStatusAlteradoEvent;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.modelo.StatusProcesso;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Suspende, desativa ou reativa um processo (HU14). Não confere o limite do plano: todo processo
 * já conta nele, qualquer que seja o status (RN09).
 */
@Service
public class MudarStatusDoProcessoCasoDeUso {

	private final ProcessoRepositorio processos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	MudarStatusDoProcessoCasoDeUso(ProcessoRepositorio processos, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.processos = processos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * Pedir o status que o processo já tem não é erro e não gera evento.
	 *
	 * @throws ProcessoNaoEncontradoException se não existir ou for de outro escritório
	 */
	@Transactional
	public void mudarStatus(UUID id, StatusProcesso novo) {
		Processo processo = processos.buscar(id).orElseThrow(ProcessoNaoEncontradoException::new);
		StatusProcesso anterior = processo.getStatus();
		if (processo.mudarStatus(novo)) {
			processos.atualizar(processo);
			eventos.publishEvent(new ProcessoStatusAlteradoEvent(tenantContext.tenantAtual(), id, anterior.name(),
					novo.name(), tenantContext.usuarioAtual(), relogio.instant()));
		}
	}

}
