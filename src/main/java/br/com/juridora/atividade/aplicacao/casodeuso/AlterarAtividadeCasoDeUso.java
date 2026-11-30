package br.com.juridora.atividade.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.atividade.AtividadeAlteradaEvent;
import br.com.juridora.atividade.DadosAtividade;
import br.com.juridora.atividade.aplicacao.comando.SalvarAtividadeComando;
import br.com.juridora.atividade.aplicacao.consulta.DadosDaAtividade;
import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.AtividadeNaoEncontradaException;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Substitui os dados de uma atividade (HU18), inclusive os vínculos. Só os vínculos novos são
 * conferidos: quem já estava continua, mesmo desativado. Sem mudança, não grava nem gera evento.
 */
@Service
public class AlterarAtividadeCasoDeUso {

	private final AtividadeRepositorio atividades;

	private final ConferenciaDeVinculos vinculos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	AlterarAtividadeCasoDeUso(AtividadeRepositorio atividades, ConferenciaDeVinculos vinculos,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.atividades = atividades;
		this.vinculos = vinculos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws AtividadeNaoEncontradaException se não existir ou for de outro escritório
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws ClienteNaoVinculavelException se o cliente novo não existir no escritório ou estiver desativado
	 * @throws ProcessoNaoVinculavelException se o processo novo não existir no escritório ou estiver desativado
	 */
	@Transactional
	public DadosDaAtividade alterar(UUID id, SalvarAtividadeComando comando) {
		Atividade atividade = atividades.buscar(id).orElseThrow(AtividadeNaoEncontradaException::new);
		vinculos.conferirCliente(atividade.getClienteId(), comando.clienteId());
		vinculos.conferirProcesso(atividade.getProcessoId(), comando.processoId());
		DadosAtividade anteriores = Retratos.dados(atividade);
		if (atividade.alterar(comando.titulo(), comando.descricao(), comando.tipo(), comando.prioridade(),
				comando.prazo(), comando.clienteId(), comando.processoId())) {
			atividade = atividades.gravar(atividade);
			eventos.publishEvent(new AtividadeAlteradaEvent(tenantContext.tenantAtual(), id, anteriores,
					Retratos.dados(atividade), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDaAtividade.de(atividade);
	}

}
