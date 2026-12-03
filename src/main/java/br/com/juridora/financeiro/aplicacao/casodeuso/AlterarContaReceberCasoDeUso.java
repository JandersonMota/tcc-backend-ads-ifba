package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.ContaAlteradaEvent;
import br.com.juridora.financeiro.DadosConta;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.aplicacao.comando.SalvarContaReceberComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaReceber;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoEditavelException;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoEncontradaException;
import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.Pagamento;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.LancamentoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Substitui os dados de uma conta a receber aberta ou atrasada (HU23, RN21), inclusive os
 * vínculos. O cliente só é conferido se mudou; o honorário, sempre que informado (soma das contas).
 * A categoria e o centro de custo (HU31) passam também às receitas já geradas pelos recebimentos.
 * Sem mudança, não grava nem gera evento.
 */
@Service
public class AlterarContaReceberCasoDeUso {

	private final ContaReceberRepositorio contas;

	private final ConferenciaDaContaReceber conferencia;

	private final ConferenciaDaClassificacao classificacao;

	private final LancamentoRepositorio lancamentos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	AlterarContaReceberCasoDeUso(ContaReceberRepositorio contas, ConferenciaDaContaReceber conferencia,
			ConferenciaDaClassificacao classificacao, LancamentoRepositorio lancamentos, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.contas = contas;
		this.conferencia = conferencia;
		this.classificacao = classificacao;
		this.lancamentos = lancamentos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ContaNaoEncontradaException se não existir ou for de outro escritório
	 * @throws ContaNaoEditavelException se estiver paga ou cancelada (RN21)
	 * @throws br.com.juridora.financeiro.dominio.modelo.ParcelaDeParcelamentoException se for parcela e o
	 *         cliente ou o honorário mudar (HU31)
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws ClienteNaoVinculavelException se o cliente novo não existir no escritório ou estiver desativado
	 * @throws HonorarioNaoVinculavelException se o honorário não existir no escritório
	 * @throws HonorarioDeOutroClienteException se o honorário não for do cliente
	 * @throws ContasExcedemHonorarioException se a soma das contas passar do valor do honorário
	 * @throws CategoriaNaoVinculavelException se a categoria nova não existir ou não for de receita (HU31)
	 * @throws CentroCustoNaoVinculavelException se o centro de custo novo não existir (HU31)
	 */
	@Transactional
	public DadosDaContaReceber alterar(UUID id, SalvarContaReceberComando comando) {
		ContaReceber conta = contas.buscarParaAlterar(id).orElseThrow(ContaNaoEncontradaException::new);
		conta.exigirEditavel();
		conta.exigirVinculosDaParcela(comando.clienteId(), comando.honorarioId());
		Dinheiro valor = Valores.dinheiro(comando.valor(), "da conta");
		conferencia.conferir(conta.getClienteId(), id, comando.clienteId(), comando.honorarioId(), valor);
		classificacao.conferir(conta.getClassificacao(), comando.classificacao(), TipoCategoria.RECEITA);
		DadosConta anteriores = Retratos.dados(conta);
		boolean alterou = conta.alterar(comando.clienteId(), comando.honorarioId(), comando.descricao(), valor,
				comando.vencimento());
		boolean classificou = conta.classificar(comando.classificacao());
		if (alterou || classificou) {
			conta = contas.gravar(conta);
			if (classificou) {
				lancamentos.classificarReceitasDosPagamentos(
						conta.getPagamentos().stream().map(Pagamento::getId).toList(), conta.getClassificacao());
			}
			eventos.publishEvent(new ContaAlteradaEvent(tenantContext.tenantAtual(), id, TipoConta.RECEBER,
					anteriores, Retratos.dados(conta), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDaContaReceber.de(conta, Conta.hoje(relogio));
	}

}
