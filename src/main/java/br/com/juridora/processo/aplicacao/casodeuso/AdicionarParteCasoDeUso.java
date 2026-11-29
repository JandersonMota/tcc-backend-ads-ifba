package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.ProcessoParteAdicionadaEvent;
import br.com.juridora.processo.aplicacao.comando.SalvarParteComando;
import br.com.juridora.processo.aplicacao.consulta.DadosDaParte;
import br.com.juridora.processo.dominio.modelo.Parte;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Acrescenta uma parte ao processo (HU15, RF14), em qualquer status do processo. */
@Service
public class AdicionarParteCasoDeUso {

	private final ProcessoRepositorio processos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	AdicionarParteCasoDeUso(ProcessoRepositorio processos, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.processos = processos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws br.com.juridora.processo.dominio.modelo.DocumentoDaParteRepetidoException se o documento já for de outra parte do processo
	 */
	@Transactional
	public DadosDaParte adicionar(UUID processoId, SalvarParteComando comando) {
		Processo processo = processos.buscarParaAlterar(processoId).orElseThrow(ProcessoNaoEncontradoException::new);
		Parte parte = processo.adicionarParte(comando.nome(), comando.tipoPessoa(), comando.documento(),
				comando.polo());
		processos.atualizar(processo);
		eventos.publishEvent(new ProcessoParteAdicionadaEvent(tenantContext.tenantAtual(), processoId, parte.getId(),
				Retratos.dadosParte(parte), tenantContext.usuarioAtual(), relogio.instant()));
		return DadosDaParte.de(parte);
	}

}
