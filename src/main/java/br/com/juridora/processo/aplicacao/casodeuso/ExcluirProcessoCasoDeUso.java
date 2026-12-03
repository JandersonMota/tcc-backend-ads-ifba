package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.ProcessoExcluidoEvent;
import br.com.juridora.processo.VinculosFinanceirosDoProcesso;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Exclui um processo de vez, em qualquer status, e libera o número e a vaga no plano (HU14, RN09).
 * Processo com honorário não sai (HU22): o processo fica travado ({@code FOR UPDATE}) enquanto a
 * porta {@link VinculosFinanceirosDoProcesso} é consultada; quem grava um honorário trava o
 * processo para leitura ({@code FOR SHARE}, {@code ProcessoApi}): se chegou antes, a exclusão
 * espera e enxerga o honorário; se chegou depois, não encontra mais o processo.
 */
@Service
public class ExcluirProcessoCasoDeUso {

	private final ProcessoRepositorio processos;

	private final VinculosFinanceirosDoProcesso financeiro;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	ExcluirProcessoCasoDeUso(ProcessoRepositorio processos, VinculosFinanceirosDoProcesso financeiro,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.processos = processos;
		this.financeiro = financeiro;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ProcessoNaoEncontradoException se não existir ou for de outro escritório
	 * @throws ProcessoComHonorariosException se o processo tiver honorário (HU22)
	 * @throws ProcessoComContratosException se o processo tiver contrato (HU31)
	 */
	@Transactional
	public void excluir(UUID id) {
		Processo processo = processos.buscarParaAlterar(id).orElseThrow(ProcessoNaoEncontradoException::new);
		if (financeiro.possuiHonorarios(id)) {
			throw new ProcessoComHonorariosException();
		}
		if (financeiro.possuiContratos(id)) {
			throw new ProcessoComContratosException();
		}
		processos.excluir(processo);
		eventos.publishEvent(new ProcessoExcluidoEvent(tenantContext.tenantAtual(), id,
				processo.getNumeroCnj().formatado(), tenantContext.usuarioAtual(), relogio.instant()));
	}

}
