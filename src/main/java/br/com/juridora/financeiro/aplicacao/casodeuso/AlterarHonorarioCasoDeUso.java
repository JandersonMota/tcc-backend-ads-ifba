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
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.HonorarioRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Substitui os dados de um honorário (HU22), inclusive os vínculos. Só os vínculos novos são
 * conferidos: quem já estava continua, mesmo desativado. Sem mudança, não grava nem gera evento.
 * <p>
 * Com contas a receber (HU23), o honorário não muda de cliente e o valor total não fica abaixo da
 * soma das contas não canceladas. O honorário é travado ({@code FOR UPDATE}), como no registro das
 * contas, para a soma não mudar no meio.
 */
@Service
public class AlterarHonorarioCasoDeUso {

	private final HonorarioRepositorio honorarios;

	private final ContaReceberRepositorio contas;

	private final ConferenciaDeClienteEProcesso vinculos;

	private final ConferenciaDoContratoDoHonorario contrato;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	AlterarHonorarioCasoDeUso(HonorarioRepositorio honorarios, ContaReceberRepositorio contas,
			ConferenciaDeClienteEProcesso vinculos, ConferenciaDoContratoDoHonorario contrato,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.honorarios = honorarios;
		this.contas = contas;
		this.vinculos = vinculos;
		this.contrato = contrato;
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
	 * @throws ContratoNaoVinculavelException se o contrato não existir no escritório ou não estiver vigente (HU31)
	 * @throws HonorarioForaDoContratoException se o cliente ou o processo não forem os do contrato (HU31)
	 * @throws HonorariosExcedemContratoException se os honorários do contrato passarem do valor dele (HU31)
	 * @throws HonorarioComContasException se mudar o cliente de um honorário com contas (HU23)
	 * @throws HonorarioAbaixoDasContasException se o valor ficar abaixo da soma das contas (HU23)
	 */
	@Transactional
	public DadosDoHonorario alterar(UUID id, SalvarHonorarioComando comando) {
		Honorario honorario = honorarios.buscarParaAlterar(id).orElseThrow(HonorarioNaoEncontradoException::new);
		Dinheiro valor = Valores.dinheiro(comando.valor(), "do honorário");
		conferirContas(honorario, comando.clienteId(), valor);
		vinculos.conferir(honorario.getClienteId(), honorario.getProcessoId(), comando.clienteId(),
				comando.processoId());
		contrato.conferir(id, honorario.getContratoId(), comando.contratoId(), comando.clienteId(),
				comando.processoId(), valor);
		DadosHonorario anteriores = Retratos.dados(honorario);
		// Sem curto-circuito: os dois precisam ser aplicados.
		boolean mudou = honorario.alterar(comando.clienteId(), comando.processoId(), comando.tipo(), valor,
				comando.descricao()) | honorario.vincularAoContrato(comando.contratoId());
		if (mudou) {
			honorario = honorarios.gravar(honorario);
			eventos.publishEvent(new HonorarioAlteradoEvent(tenantContext.tenantAtual(), id, anteriores,
					Retratos.dados(honorario), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDoHonorario.de(honorario);
	}

	private void conferirContas(Honorario honorario, UUID cliente, Dinheiro valor) {
		if (!contas.existeDoHonorario(honorario.getId())) {
			return;
		}
		if (cliente != null && !cliente.equals(honorario.getClienteId())) {
			throw HonorarioComContasException.naTrocaDeCliente();
		}
		Dinheiro soma = contas.somarDoHonorario(honorario.getId(), null);
		if (soma.maiorQue(valor)) {
			throw new HonorarioAbaixoDasContasException(soma);
		}
	}

}
