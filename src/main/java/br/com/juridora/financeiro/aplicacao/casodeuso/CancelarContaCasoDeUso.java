package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.ContaCanceladaEvent;
import br.com.juridora.financeiro.DadosConta;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaPagar;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaReceber;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoEditavelException;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoEncontradaException;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cancela uma conta aberta ou atrasada (HU23, diagrama de estados da conta). A conta continua na
 * lista, como {@code CANCELADA}, e sai da soma das contas do honorário. Cancelar de novo não muda
 * nada nem gera evento.
 */
@Service
public class CancelarContaCasoDeUso {

	private final ContaReceberRepositorio contasReceber;

	private final ContaPagarRepositorio contasPagar;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	CancelarContaCasoDeUso(ContaReceberRepositorio contasReceber, ContaPagarRepositorio contasPagar,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.contasReceber = contasReceber;
		this.contasPagar = contasPagar;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ContaNaoEncontradaException se não existir ou for de outro escritório
	 * @throws ContaNaoEditavelException se estiver paga (RN21)
	 */
	@Transactional
	public DadosDaContaReceber cancelarReceber(UUID id) {
		ContaReceber conta = contasReceber.buscarParaAlterar(id).orElseThrow(ContaNaoEncontradaException::new);
		DadosConta anteriores = Retratos.dados(conta);
		if (conta.cancelar()) {
			conta = contasReceber.gravar(conta);
			publicar(id, TipoConta.RECEBER, anteriores, Retratos.dados(conta));
		}
		return DadosDaContaReceber.de(conta, Conta.hoje(relogio));
	}

	/**
	 * @throws ContaNaoEncontradaException se não existir ou for de outro escritório
	 * @throws ContaNaoEditavelException se estiver paga (RN21)
	 */
	@Transactional
	public DadosDaContaPagar cancelarPagar(UUID id) {
		ContaPagar conta = contasPagar.buscarParaAlterar(id).orElseThrow(ContaNaoEncontradaException::new);
		DadosConta anteriores = Retratos.dados(conta);
		if (conta.cancelar()) {
			conta = contasPagar.gravar(conta);
			publicar(id, TipoConta.PAGAR, anteriores, Retratos.dados(conta));
		}
		return DadosDaContaPagar.de(conta, Conta.hoje(relogio));
	}

	private void publicar(UUID id, TipoConta tipo, DadosConta anteriores, DadosConta atuais) {
		eventos.publishEvent(new ContaCanceladaEvent(tenantContext.tenantAtual(), id, tipo, anteriores, atuais,
				tenantContext.usuarioAtual(), relogio.instant()));
	}

}
