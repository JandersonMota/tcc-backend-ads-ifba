package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.DadosHonorario;
import br.com.juridora.financeiro.HonorarioAlteradoEvent;
import br.com.juridora.financeiro.aplicacao.comando.SalvarHonorarioComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoHonorario;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.Honorario;
import br.com.juridora.financeiro.dominio.modelo.HonorarioNaoEncontradoException;
import br.com.juridora.financeiro.dominio.repositorio.HonorarioRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Substitui os dados de um honorário (HU22), inclusive os vínculos. Só os vínculos novos são
 * conferidos: quem já estava continua, mesmo desativado. Sem mudança, não grava nem gera evento.
 */
@Service
public class AlterarHonorarioCasoDeUso {

	private final HonorarioRepositorio honorarios;

	private final ConferenciaDeVinculosDoHonorario vinculos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	AlterarHonorarioCasoDeUso(HonorarioRepositorio honorarios, ConferenciaDeVinculosDoHonorario vinculos,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.honorarios = honorarios;
		this.vinculos = vinculos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws HonorarioNaoEncontradoException se não existir ou for de outro escritório
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws ClienteNaoVinculavelException se o cliente novo não existir no escritório ou estiver desativado
	 * @throws ProcessoNaoVinculavelException se o processo novo não existir no escritório ou estiver desativado
	 * @throws ClienteForaDoProcessoException se o cliente não estiver vinculado ao processo
	 */
	@Transactional
	public DadosDoHonorario alterar(UUID id, SalvarHonorarioComando comando) {
		Honorario honorario = honorarios.buscar(id).orElseThrow(HonorarioNaoEncontradoException::new);
		Dinheiro valor = Valores.dinheiro(comando.valor());
		vinculos.conferir(honorario.getClienteId(), honorario.getProcessoId(), comando.clienteId(),
				comando.processoId());
		DadosHonorario anteriores = Retratos.dados(honorario);
		if (honorario.alterar(comando.clienteId(), comando.processoId(), comando.tipo(), valor,
				comando.descricao())) {
			honorario = honorarios.gravar(honorario);
			eventos.publishEvent(new HonorarioAlteradoEvent(tenantContext.tenantAtual(), id, anteriores,
					Retratos.dados(honorario), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDoHonorario.de(honorario);
	}

}
