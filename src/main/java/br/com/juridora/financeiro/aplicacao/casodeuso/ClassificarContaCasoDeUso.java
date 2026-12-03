package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.ContaAlteradaEvent;
import br.com.juridora.financeiro.DadosConta;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaPagar;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaReceber;
import br.com.juridora.financeiro.dominio.modelo.Classificacao;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoEncontradaException;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import br.com.juridora.financeiro.dominio.modelo.Pagamento;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.LancamentoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Troca só a categoria e o centro de custo de uma conta, em qualquer status (HU31): classificar não
 * muda valores, por isso vale também para a conta paga ou cancelada, que não é editada (RN21). As
 * receitas ou despesas já geradas pelos pagamentos passam à classificação nova. A conta é travada
 * ({@code FOR UPDATE}), como na edição. Sem mudança, não grava nem gera evento.
 */
@Service
public class ClassificarContaCasoDeUso {

	private final ContaReceberRepositorio contasReceber;

	private final ContaPagarRepositorio contasPagar;

	private final ConferenciaDaClassificacao classificacao;

	private final LancamentoRepositorio lancamentos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	ClassificarContaCasoDeUso(ContaReceberRepositorio contasReceber, ContaPagarRepositorio contasPagar,
			ConferenciaDaClassificacao classificacao, LancamentoRepositorio lancamentos, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.contasReceber = contasReceber;
		this.contasPagar = contasPagar;
		this.classificacao = classificacao;
		this.lancamentos = lancamentos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ContaNaoEncontradaException se não existir ou for de outro escritório
	 * @throws CategoriaNaoVinculavelException se a categoria nova não existir ou não for de receita
	 * @throws CentroCustoNaoVinculavelException se o centro de custo novo não existir
	 */
	@Transactional
	public DadosDaContaReceber classificarReceber(UUID id, Classificacao nova) {
		ContaReceber conta = contasReceber.buscarParaAlterar(id).orElseThrow(ContaNaoEncontradaException::new);
		classificacao.conferir(conta.getClassificacao(), nova, TipoCategoria.RECEITA);
		DadosConta anteriores = Retratos.dados(conta);
		if (conta.classificar(nova)) {
			conta = contasReceber.gravar(conta);
			lancamentos.classificarReceitasDosPagamentos(pagamentos(conta), conta.getClassificacao());
			publicar(id, TipoConta.RECEBER, anteriores, Retratos.dados(conta));
		}
		return DadosDaContaReceber.de(conta, Conta.hoje(relogio));
	}

	/**
	 * @throws ContaNaoEncontradaException se não existir ou for de outro escritório
	 * @throws CategoriaNaoVinculavelException se a categoria nova não existir ou não for de despesa
	 * @throws CentroCustoNaoVinculavelException se o centro de custo novo não existir
	 */
	@Transactional
	public DadosDaContaPagar classificarPagar(UUID id, Classificacao nova) {
		ContaPagar conta = contasPagar.buscarParaAlterar(id).orElseThrow(ContaNaoEncontradaException::new);
		classificacao.conferir(conta.getClassificacao(), nova, TipoCategoria.DESPESA);
		DadosConta anteriores = Retratos.dados(conta);
		if (conta.classificar(nova)) {
			conta = contasPagar.gravar(conta);
			lancamentos.classificarDespesasDosPagamentos(pagamentos(conta), conta.getClassificacao());
			publicar(id, TipoConta.PAGAR, anteriores, Retratos.dados(conta));
		}
		return DadosDaContaPagar.de(conta, Conta.hoje(relogio));
	}

	private static List<UUID> pagamentos(Conta conta) {
		return conta.getPagamentos().stream().map(Pagamento::getId).toList();
	}

	private void publicar(UUID id, TipoConta tipo, DadosConta anteriores, DadosConta atuais) {
		eventos.publishEvent(new ContaAlteradaEvent(tenantContext.tenantAtual(), id, tipo, anteriores, atuais,
				tenantContext.usuarioAtual(), relogio.instant()));
	}

}
