package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.ContaExcluidaEvent;
import br.com.juridora.financeiro.ContaRegistradaEvent;
import br.com.juridora.financeiro.DadosConta;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.aplicacao.comando.ParcelarContaPagarComando;
import br.com.juridora.financeiro.aplicacao.comando.ParcelarContaReceberComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaPagar;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaReceber;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoParcelamento;
import br.com.juridora.financeiro.dominio.modelo.Classificacao;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.ContaComPagamentosException;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import br.com.juridora.financeiro.dominio.modelo.Parcela;
import br.com.juridora.financeiro.dominio.modelo.Parcelamento;
import br.com.juridora.financeiro.dominio.modelo.ParcelamentoNaoEncontradoException;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;
import br.com.juridora.financeiro.dominio.modelo.TipoParcelamento;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ParcelamentoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Parcela contas a receber e a pagar e exclui parcelamentos (HU31, RF35). Cada parcela é uma conta
 * comum, registrada com o evento de sempre (a auditoria guarda uma linha por parcela, com o
 * parcelamento e o número). O parcelamento só sai inteiro e se nenhuma parcela tiver pagamento.
 */
@Service
public class ParcelamentosCasoDeUso {

	private final ParcelamentoRepositorio parcelamentos;

	private final ContaReceberRepositorio contasReceber;

	private final ContaPagarRepositorio contasPagar;

	private final ConferenciaDaContaReceber conferencia;

	private final ConferenciaDaClassificacao classificacao;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	ParcelamentosCasoDeUso(ParcelamentoRepositorio parcelamentos, ContaReceberRepositorio contasReceber,
			ContaPagarRepositorio contasPagar, ConferenciaDaContaReceber conferencia,
			ConferenciaDaClassificacao classificacao, TenantContext tenantContext, ApplicationEventPublisher eventos,
			Clock relogio) {
		this.parcelamentos = parcelamentos;
		this.contasReceber = contasReceber;
		this.contasPagar = contasPagar;
		this.conferencia = conferencia;
		this.classificacao = classificacao;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * Divide o valor total em contas a receber do cliente, todas abertas. Com honorário, as contas
	 * não canceladas dele, somadas ao total, não passam do valor do honorário (HU23).
	 *
	 * @throws ValidacaoException se algum dado for inválido
	 * @throws ClienteNaoVinculavelException se o cliente não existir no escritório ou estiver desativado
	 * @throws HonorarioNaoVinculavelException se o honorário não existir no escritório
	 * @throws HonorarioDeOutroClienteException se o honorário não for do cliente
	 * @throws ContasExcedemHonorarioException se o total passar do que falta no honorário
	 * @throws CategoriaNaoVinculavelException se a categoria não existir ou não for de receita
	 * @throws CentroCustoNaoVinculavelException se o centro de custo não existir
	 */
	@Transactional
	public DadosDoParcelamento<DadosDaContaReceber> parcelarReceber(ParcelarContaReceberComando comando) {
		Parcelamento parcelamento = new Parcelamento(TipoParcelamento.RECEBER, comando.descricao(),
				Valores.dinheiro(comando.valorTotal(), "total do parcelamento"), quantidade(comando.parcelas()),
				comando.primeiroVencimento());
		List<Parcela> parcelas = parcelamento.parcelas();
		List<ContaReceber> contas = new ArrayList<>(parcelas.size());
		for (Parcela parcela : parcelas) {
			contas.add(new ContaReceber(comando.clienteId(), comando.honorarioId(), parcela.descricao(),
					parcela.valor(), parcela.vencimento()));
		}
		conferencia.conferir(null, null, comando.clienteId(), comando.honorarioId(), parcelamento.getValorTotal());
		classificacao.conferir(Classificacao.NENHUMA, comando.classificacao(), TipoCategoria.RECEITA);
		parcelamento = parcelamentos.gravar(parcelamento);
		vincular(parcelamento, parcelas, contas, comando.classificacao());
		contas = contasReceber.gravarNovas(contas);
		for (ContaReceber conta : contas) {
			publicarRegistro(conta.getId(), TipoConta.RECEBER, Retratos.dados(conta));
		}
		LocalDate hoje = Conta.hoje(relogio);
		return DadosDoParcelamento.de(parcelamento,
				contas.stream().map(conta -> DadosDaContaReceber.de(conta, hoje)).toList());
	}

	/**
	 * Divide o valor total em contas a pagar ao fornecedor, todas abertas.
	 *
	 * @throws ValidacaoException se algum dado for inválido
	 * @throws CategoriaNaoVinculavelException se a categoria não existir ou não for de despesa
	 * @throws CentroCustoNaoVinculavelException se o centro de custo não existir
	 */
	@Transactional
	public DadosDoParcelamento<DadosDaContaPagar> parcelarPagar(ParcelarContaPagarComando comando) {
		Parcelamento parcelamento = new Parcelamento(TipoParcelamento.PAGAR, comando.descricao(),
				Valores.dinheiro(comando.valorTotal(), "total do parcelamento"), quantidade(comando.parcelas()),
				comando.primeiroVencimento());
		List<Parcela> parcelas = parcelamento.parcelas();
		List<ContaPagar> contas = new ArrayList<>(parcelas.size());
		for (Parcela parcela : parcelas) {
			contas.add(new ContaPagar(comando.fornecedor(), parcela.descricao(), parcela.valor(), parcela.vencimento()));
		}
		classificacao.conferir(Classificacao.NENHUMA, comando.classificacao(), TipoCategoria.DESPESA);
		parcelamento = parcelamentos.gravar(parcelamento);
		vincular(parcelamento, parcelas, contas, comando.classificacao());
		contas = contasPagar.gravarNovas(contas);
		for (ContaPagar conta : contas) {
			publicarRegistro(conta.getId(), TipoConta.PAGAR, Retratos.dados(conta));
		}
		LocalDate hoje = Conta.hoje(relogio);
		return DadosDoParcelamento.de(parcelamento,
				contas.stream().map(conta -> DadosDaContaPagar.de(conta, hoje)).toList());
	}

	/**
	 * Exclui o parcelamento e todas as parcelas, inclusive as canceladas; a auditoria guarda o que
	 * cada uma tinha.
	 *
	 * @throws ParcelamentoNaoEncontradoException se não existir, for de outro escritório ou de contas a pagar
	 * @throws ContaComPagamentosException se alguma parcela tiver pagamento (estorne antes)
	 */
	@Transactional
	public void excluirReceber(UUID id) {
		Parcelamento parcelamento = parcelamentos.buscarParaAlterar(id, TipoParcelamento.RECEBER)
				.orElseThrow(ParcelamentoNaoEncontradoException::new);
		List<ContaReceber> contas = contasReceber.doParcelamentoParaAlterar(id);
		contas.forEach(Conta::exigirSemPagamentos);
		List<DadosConta> retratos = contas.stream().map(Retratos::dados).toList();
		List<UUID> ids = contas.stream().map(Conta::getId).toList();
		contasReceber.excluirTodas(contas);
		parcelamentos.excluir(parcelamento);
		publicarExclusoes(ids, retratos, TipoConta.RECEBER);
	}

	/**
	 * Exclui o parcelamento e todas as parcelas, inclusive as canceladas; a auditoria guarda o que
	 * cada uma tinha.
	 *
	 * @throws ParcelamentoNaoEncontradoException se não existir, for de outro escritório ou de contas a receber
	 * @throws ContaComPagamentosException se alguma parcela tiver pagamento (estorne antes)
	 */
	@Transactional
	public void excluirPagar(UUID id) {
		Parcelamento parcelamento = parcelamentos.buscarParaAlterar(id, TipoParcelamento.PAGAR)
				.orElseThrow(ParcelamentoNaoEncontradoException::new);
		List<ContaPagar> contas = contasPagar.doParcelamentoParaAlterar(id);
		contas.forEach(Conta::exigirSemPagamentos);
		List<DadosConta> retratos = contas.stream().map(Retratos::dados).toList();
		List<UUID> ids = contas.stream().map(Conta::getId).toList();
		contasPagar.excluirTodas(contas);
		parcelamentos.excluir(parcelamento);
		publicarExclusoes(ids, retratos, TipoConta.PAGAR);
	}

	private static int quantidade(Integer parcelas) {
		if (parcelas == null) {
			throw new ValidacaoException("A quantidade de parcelas é obrigatória.");
		}
		return parcelas;
	}

	private static void vincular(Parcelamento parcelamento, List<Parcela> parcelas, List<? extends Conta> contas,
			Classificacao classificacao) {
		for (int i = 0; i < contas.size(); i++) {
			contas.get(i).tornarParcela(parcelamento.getId(), parcelas.get(i).numero());
			contas.get(i).classificar(classificacao);
		}
	}

	private void publicarRegistro(UUID contaId, TipoConta tipo, DadosConta dados) {
		eventos.publishEvent(new ContaRegistradaEvent(tenantContext.tenantAtual(), contaId, tipo, dados,
				tenantContext.usuarioAtual(), relogio.instant()));
	}

	private void publicarExclusoes(List<UUID> ids, List<DadosConta> retratos, TipoConta tipo) {
		for (int i = 0; i < ids.size(); i++) {
			eventos.publishEvent(new ContaExcluidaEvent(tenantContext.tenantAtual(), ids.get(i), tipo,
					retratos.get(i), tenantContext.usuarioAtual(), relogio.instant()));
		}
	}

}
