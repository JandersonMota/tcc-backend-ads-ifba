package br.com.juridora.atividade.aplicacao.casodeuso;

import java.time.Clock;

import br.com.juridora.atividade.AtividadeCriadaEvent;
import br.com.juridora.atividade.aplicacao.comando.SalvarAtividadeComando;
import br.com.juridora.atividade.aplicacao.consulta.DadosDaAtividade;
import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cria uma atividade (HU18, RF18), a fazer e sob a responsabilidade de quem a criou. Cliente e
 * processo são opcionais; os informados são conferidos pelas APIs deles.
 */
@Service
public class CriarAtividadeCasoDeUso {

	private final AtividadeRepositorio atividades;

	private final ConferenciaDeVinculos vinculos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	CriarAtividadeCasoDeUso(AtividadeRepositorio atividades, ConferenciaDeVinculos vinculos,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.atividades = atividades;
		this.vinculos = vinculos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws ClienteNaoVinculavelException se o cliente não existir no escritório ou estiver desativado
	 * @throws ProcessoNaoVinculavelException se o processo não existir no escritório ou estiver desativado
	 */
	@Transactional
	public DadosDaAtividade criar(SalvarAtividadeComando comando) {
		Atividade atividade = new Atividade(comando.titulo(), comando.descricao(), comando.tipo(),
				comando.prioridade(), comando.prazo(), comando.clienteId(), comando.processoId(),
				tenantContext.usuarioAtual());
		vinculos.conferirCliente(null, comando.clienteId());
		vinculos.conferirProcesso(null, comando.processoId());
		atividade = atividades.gravar(atividade);
		eventos.publishEvent(new AtividadeCriadaEvent(tenantContext.tenantAtual(), atividade.getId(),
				Retratos.dados(atividade), tenantContext.usuarioAtual(), relogio.instant()));
		return DadosDaAtividade.de(atividade);
	}

}
