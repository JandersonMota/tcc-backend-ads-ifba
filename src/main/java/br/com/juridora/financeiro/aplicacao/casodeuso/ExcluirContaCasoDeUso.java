package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.ContaExcluidaEvent;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoEncontradaException;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Exclui uma conta de vez (HU23), em qualquer status; a auditoria guarda o que ela tinha. Como ainda
 * não há pagamentos (HU24), nenhuma conta tem baixa a perder; a HU24 passa a recusar a exclusão de
 * conta com pagamento. Depois disso, o honorário e o cliente podem ser excluídos, se não tiverem
 * outras contas.
 */
@Service
public class ExcluirContaCasoDeUso {

	private final ContaReceberRepositorio contasReceber;

	private final ContaPagarRepositorio contasPagar;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	ExcluirContaCasoDeUso(ContaReceberRepositorio contasReceber, ContaPagarRepositorio contasPagar,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.contasReceber = contasReceber;
		this.contasPagar = contasPagar;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/** @throws ContaNaoEncontradaException se não existir ou for de outro escritório */
	@Transactional
	public void excluirReceber(UUID id) {
		ContaReceber conta = contasReceber.buscarParaAlterar(id).orElseThrow(ContaNaoEncontradaException::new);
		contasReceber.excluir(conta);
		eventos.publishEvent(new ContaExcluidaEvent(tenantContext.tenantAtual(), id, TipoConta.RECEBER,
				Retratos.dados(conta), tenantContext.usuarioAtual(), relogio.instant()));
	}

	/** @throws ContaNaoEncontradaException se não existir ou for de outro escritório */
	@Transactional
	public void excluirPagar(UUID id) {
		ContaPagar conta = contasPagar.buscarParaAlterar(id).orElseThrow(ContaNaoEncontradaException::new);
		contasPagar.excluir(conta);
		eventos.publishEvent(new ContaExcluidaEvent(tenantContext.tenantAtual(), id, TipoConta.PAGAR,
				Retratos.dados(conta), tenantContext.usuarioAtual(), relogio.instant()));
	}

}
