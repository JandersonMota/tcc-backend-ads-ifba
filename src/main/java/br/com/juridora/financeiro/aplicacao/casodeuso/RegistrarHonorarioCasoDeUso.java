package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.HonorarioRegistradoEvent;
import br.com.juridora.financeiro.aplicacao.comando.SalvarHonorarioComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoHonorario;
import br.com.juridora.financeiro.dominio.modelo.Honorario;
import br.com.juridora.financeiro.dominio.repositorio.HonorarioRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registra um honorário (HU22, RF25) de um cliente ativo e, se informado, de um processo não
 * desativado que tenha esse cliente.
 */
@Service
public class RegistrarHonorarioCasoDeUso {

	private final HonorarioRepositorio honorarios;

	private final ConferenciaDeClienteEProcesso vinculos;

	private final ConferenciaDoContratoDoHonorario contrato;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	RegistrarHonorarioCasoDeUso(HonorarioRepositorio honorarios, ConferenciaDeClienteEProcesso vinculos,
			ConferenciaDoContratoDoHonorario contrato, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.honorarios = honorarios;
		this.vinculos = vinculos;
		this.contrato = contrato;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws ClienteNaoVinculavelException se o cliente não existir no escritório ou estiver desativado
	 * @throws ProcessoNaoVinculavelException se o processo não existir no escritório ou estiver desativado
	 * @throws ClienteForaDoProcessoException se o cliente não estiver vinculado ao processo
	 * @throws ContratoNaoVinculavelException se o contrato não existir no escritório ou não estiver vigente (HU31)
	 * @throws HonorarioForaDoContratoException se o cliente ou o processo não forem os do contrato (HU31)
	 * @throws HonorariosExcedemContratoException se os honorários do contrato passarem do valor dele (HU31)
	 */
	@Transactional
	public DadosDoHonorario registrar(SalvarHonorarioComando comando) {
		Honorario honorario = new Honorario(comando.clienteId(), comando.processoId(), comando.tipo(),
				Valores.dinheiro(comando.valor(), "do honorário"), comando.descricao());
		vinculos.conferir(null, null, comando.clienteId(), comando.processoId());
		contrato.conferir(null, null, comando.contratoId(), comando.clienteId(), comando.processoId(),
				honorario.getValor());
		honorario.vincularAoContrato(comando.contratoId());
		honorario = honorarios.gravar(honorario);
		eventos.publishEvent(new HonorarioRegistradoEvent(tenantContext.tenantAtual(), honorario.getId(),
				Retratos.dados(honorario), tenantContext.usuarioAtual(), relogio.instant()));
		return DadosDoHonorario.de(honorario);
	}

}
