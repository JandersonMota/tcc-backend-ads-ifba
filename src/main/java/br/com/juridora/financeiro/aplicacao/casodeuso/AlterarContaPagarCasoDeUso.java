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
import br.com.juridora.financeiro.dominio.modelo.Pagamento;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.LancamentoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Substitui os dados de uma conta a pagar aberta ou atrasada (HU23, RN21), inclusive a categoria e
 * o centro de custo (HU31), que passam também às despesas já geradas pelos pagamentos. Sem mudança,
 * não grava nem gera evento.
 */
@Service
public class AlterarContaPagarCasoDeUso {

	private final ContaPagarRepositorio contas;

	private final ConferenciaDaClassificacao classificacao;

	private final LancamentoRepositorio lancamentos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	AlterarContaPagarCasoDeUso(ContaPagarRepositorio contas, ConferenciaDaClassificacao classificacao,
			LancamentoRepositorio lancamentos, TenantContext tenantContext, ApplicationEventPublisher eventos,
			Clock relogio) {
		this.contas = contas;
		this.classificacao = classificacao;
		this.lancamentos = lancamentos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ContaNaoEncontradaException se não existir ou for de outro escritório
	 * @throws ContaNaoEditavelException se estiver paga ou cancelada (RN21)
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws CategoriaNaoVinculavelException se a categoria nova não existir ou não for de despesa (HU31)
	 * @throws CentroCustoNaoVinculavelException se o centro de custo novo não existir (HU31)
	 */
	@Transactional
	public DadosDaContaPagar alterar(UUID id, SalvarContaPagarComando comando) {
		ContaPagar conta = contas.buscarParaAlterar(id).orElseThrow(ContaNaoEncontradaException::new);
		conta.exigirEditavel();
		classificacao.conferir(conta.getClassificacao(), comando.classificacao(), TipoCategoria.DESPESA);
		DadosConta anteriores = Retratos.dados(conta);
		boolean alterou = conta.alterar(comando.fornecedor(), comando.descricao(),
				Valores.dinheiro(comando.valor(), "da conta"), comando.vencimento());
		boolean classificou = conta.classificar(comando.classificacao());
		if (alterou || classificou) {
			conta = contas.gravar(conta);
			if (classificou) {
				lancamentos.classificarDespesasDosPagamentos(
						conta.getPagamentos().stream().map(Pagamento::getId).toList(), conta.getClassificacao());
			}
			eventos.publishEvent(new ContaAlteradaEvent(tenantContext.tenantAtual(), id, TipoConta.PAGAR,
					anteriores, Retratos.dados(conta), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDaContaPagar.de(conta, Conta.hoje(relogio));
	}

}
