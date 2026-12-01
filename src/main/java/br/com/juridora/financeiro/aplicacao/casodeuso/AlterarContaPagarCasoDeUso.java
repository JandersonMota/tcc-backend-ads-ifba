package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.ContaAlteradaEvent;
import br.com.juridora.financeiro.DadosConta;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.aplicacao.comando.SalvarContaPagarComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaPagar;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoEditavelException;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoEncontradaException;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Substitui os dados de uma conta a pagar aberta ou atrasada (HU23, RN21). Sem mudança, não grava
 * nem gera evento.
 */
@Service
public class AlterarContaPagarCasoDeUso {

	private final ContaPagarRepositorio contas;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	AlterarContaPagarCasoDeUso(ContaPagarRepositorio contas, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.contas = contas;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ContaNaoEncontradaException se não existir ou for de outro escritório
	 * @throws ContaNaoEditavelException se estiver paga ou cancelada (RN21)
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 */
	@Transactional
	public DadosDaContaPagar alterar(UUID id, SalvarContaPagarComando comando) {
		ContaPagar conta = contas.buscarParaAlterar(id).orElseThrow(ContaNaoEncontradaException::new);
		conta.exigirEditavel();
		DadosConta anteriores = Retratos.dados(conta);
		if (conta.alterar(comando.fornecedor(), comando.descricao(), Valores.dinheiro(comando.valor(), "da conta"),
				comando.vencimento())) {
			conta = contas.gravar(conta);
			eventos.publishEvent(new ContaAlteradaEvent(tenantContext.tenantAtual(), id, TipoConta.PAGAR,
					anteriores, Retratos.dados(conta), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDaContaPagar.de(conta, Conta.hoje(relogio));
	}

}
