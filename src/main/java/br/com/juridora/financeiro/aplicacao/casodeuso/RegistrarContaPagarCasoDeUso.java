package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.ContaRegistradaEvent;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.aplicacao.comando.SalvarContaPagarComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaPagar;
import br.com.juridora.financeiro.dominio.modelo.Classificacao;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registra uma conta a pagar (HU23, RF29) a um fornecedor, com categoria de despesa e centro de
 * custo opcionais (HU31); a conta nasce {@code ABERTA}.
 */
@Service
public class RegistrarContaPagarCasoDeUso {

	private final ContaPagarRepositorio contas;

	private final ConferenciaDaClassificacao classificacao;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	RegistrarContaPagarCasoDeUso(ContaPagarRepositorio contas, ConferenciaDaClassificacao classificacao,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.contas = contas;
		this.classificacao = classificacao;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws CategoriaNaoVinculavelException se a categoria não existir ou não for de despesa (HU31)
	 * @throws CentroCustoNaoVinculavelException se o centro de custo não existir (HU31)
	 */
	@Transactional
	public DadosDaContaPagar registrar(SalvarContaPagarComando comando) {
		ContaPagar conta = new ContaPagar(comando.fornecedor(), comando.descricao(),
				Valores.dinheiro(comando.valor(), "da conta"), comando.vencimento());
		classificacao.conferir(Classificacao.NENHUMA, comando.classificacao(), TipoCategoria.DESPESA);
		conta.classificar(comando.classificacao());
		conta = contas.gravar(conta);
		eventos.publishEvent(new ContaRegistradaEvent(tenantContext.tenantAtual(), conta.getId(), TipoConta.PAGAR,
				Retratos.dados(conta), tenantContext.usuarioAtual(), relogio.instant()));
		return DadosDaContaPagar.de(conta, Conta.hoje(relogio));
	}

}
