package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.ContaRegistradaEvent;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.aplicacao.comando.SalvarContaReceberComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaReceber;
import br.com.juridora.financeiro.dominio.modelo.Classificacao;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registra uma conta a receber (HU23, RF28) de um cliente ativo, avulsa ou de um honorário dele.
 * A conta nasce {@code ABERTA}.
 */
@Service
public class RegistrarContaReceberCasoDeUso {

	private final ContaReceberRepositorio contas;

	private final ConferenciaDaContaReceber conferencia;

	private final ConferenciaDaClassificacao classificacao;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	RegistrarContaReceberCasoDeUso(ContaReceberRepositorio contas, ConferenciaDaContaReceber conferencia,
			ConferenciaDaClassificacao classificacao, TenantContext tenantContext, ApplicationEventPublisher eventos,
			Clock relogio) {
		this.contas = contas;
		this.conferencia = conferencia;
		this.classificacao = classificacao;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws ClienteNaoVinculavelException se o cliente não existir no escritório ou estiver desativado
	 * @throws HonorarioNaoVinculavelException se o honorário não existir no escritório
	 * @throws HonorarioDeOutroClienteException se o honorário não for do cliente
	 * @throws ContasExcedemHonorarioException se a soma das contas passar do valor do honorário
	 * @throws CategoriaNaoVinculavelException se a categoria não existir ou não for de receita (HU31)
	 * @throws CentroCustoNaoVinculavelException se o centro de custo não existir (HU31)
	 */
	@Transactional
	public DadosDaContaReceber registrar(SalvarContaReceberComando comando) {
		ContaReceber conta = new ContaReceber(comando.clienteId(), comando.honorarioId(), comando.descricao(),
				Valores.dinheiro(comando.valor(), "da conta"), comando.vencimento());
		conferencia.conferir(null, null, conta.getClienteId(), conta.getHonorarioId(), conta.getValor());
		classificacao.conferir(Classificacao.NENHUMA, comando.classificacao(), TipoCategoria.RECEITA);
		conta.classificar(comando.classificacao());
		conta = contas.gravar(conta);
		eventos.publishEvent(new ContaRegistradaEvent(tenantContext.tenantAtual(), conta.getId(), TipoConta.RECEBER,
				Retratos.dados(conta), tenantContext.usuarioAtual(), relogio.instant()));
		return DadosDaContaReceber.de(conta, Conta.hoje(relogio));
	}

}
