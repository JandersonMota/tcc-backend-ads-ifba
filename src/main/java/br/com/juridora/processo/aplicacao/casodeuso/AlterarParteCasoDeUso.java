package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.DadosParte;
import br.com.juridora.processo.ProcessoParteAlteradaEvent;
import br.com.juridora.processo.aplicacao.comando.SalvarParteComando;
import br.com.juridora.processo.aplicacao.consulta.DadosDaParte;
import br.com.juridora.processo.dominio.modelo.Parte;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Substitui os dados de uma parte do processo (HU15); salvar os mesmos dados não gera evento. */
@Service
public class AlterarParteCasoDeUso {

	private final ProcessoRepositorio processos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	AlterarParteCasoDeUso(ProcessoRepositorio processos, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.processos = processos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws br.com.juridora.processo.dominio.modelo.ParteNaoEncontradaException se a parte não for do processo
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws br.com.juridora.processo.dominio.modelo.DocumentoDaParteRepetidoException se o documento já for de outra parte do processo
	 */
	@Transactional
	public DadosDaParte alterar(UUID processoId, UUID parteId, SalvarParteComando comando) {
		Processo processo = processos.buscarParaAlterar(processoId).orElseThrow(ProcessoNaoEncontradoException::new);
		DadosParte anteriores = Retratos.dadosParte(processo.parte(parteId));
		if (processo.alterarParte(parteId, comando.nome(), comando.tipoPessoa(), comando.documento(),
				comando.polo())) {
			processos.atualizar(processo);
			eventos.publishEvent(new ProcessoParteAlteradaEvent(tenantContext.tenantAtual(), processoId, parteId,
					anteriores, Retratos.dadosParte(processo.parte(parteId)), tenantContext.usuarioAtual(),
					relogio.instant()));
		}
		Parte parte = processo.parte(parteId);
		return DadosDaParte.de(parte);
	}

}
