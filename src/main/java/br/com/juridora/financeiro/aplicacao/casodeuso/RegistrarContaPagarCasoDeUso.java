package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.ContaRegistradaEvent;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.aplicacao.comando.SalvarContaPagarComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaPagar;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registra uma conta a pagar (HU23, RF29) a um fornecedor; a conta nasce {@code ABERTA}. */
@Service
public class RegistrarContaPagarCasoDeUso {

	private final ContaPagarRepositorio contas;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	RegistrarContaPagarCasoDeUso(ContaPagarRepositorio contas, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.contas = contas;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/** @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido */
	@Transactional
	public DadosDaContaPagar registrar(SalvarContaPagarComando comando) {
		ContaPagar conta = contas.gravar(new ContaPagar(comando.fornecedor(), comando.descricao(),
				Valores.dinheiro(comando.valor(), "da conta"), comando.vencimento()));
		eventos.publishEvent(new ContaRegistradaEvent(tenantContext.tenantAtual(), conta.getId(), TipoConta.PAGAR,
				Retratos.dados(conta), tenantContext.usuarioAtual(), relogio.instant()));
		return DadosDaContaPagar.de(conta, Conta.hoje(relogio));
	}

}
