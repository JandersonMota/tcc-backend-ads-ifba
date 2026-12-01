package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.DadosLancamento;
import br.com.juridora.financeiro.LancamentoAlteradoEvent;
import br.com.juridora.financeiro.LancamentoExcluidoEvent;
import br.com.juridora.financeiro.LancamentoRegistradoEvent;
import br.com.juridora.financeiro.TipoLancamento;
import br.com.juridora.financeiro.aplicacao.comando.SalvarLancamentoComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoLancamento;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.Despesa;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.Lancamento;
import br.com.juridora.financeiro.dominio.modelo.LancamentoDePagamentoException;
import br.com.juridora.financeiro.dominio.modelo.LancamentoNaoEncontradoException;
import br.com.juridora.financeiro.dominio.modelo.Receita;
import br.com.juridora.financeiro.dominio.repositorio.LancamentoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registra, edita e exclui receitas e despesas avulsas (HU25, RF26, RF27): descrição, valor e data
 * do caixa (nunca futura). As geradas por pagamento de conta (RN19) não são editadas nem excluídas
 * aqui (422; saem pelo estorno). Edição sem mudança não grava nem gera evento.
 */
@Service
public class LancamentosAvulsosCasoDeUso {

	private final LancamentoRepositorio lancamentos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	LancamentosAvulsosCasoDeUso(LancamentoRepositorio lancamentos, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.lancamentos = lancamentos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	// ------------------------------------------------------------------ receitas

	/** @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido */
	@Transactional
	public DadosDoLancamento registrarReceita(SalvarLancamentoComando comando) {
		Receita receita = lancamentos.gravar(Receita.avulsa(comando.descricao(), valor(comando), comando.data(),
				hoje()));
		publicarRegistro(receita, TipoLancamento.RECEITA);
		return DadosDoLancamento.de(receita);
	}

	/**
	 * @throws LancamentoNaoEncontradoException se não existir ou for de outro escritório
	 * @throws LancamentoDePagamentoException se foi gerada por um pagamento
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 */
	@Transactional
	public DadosDoLancamento alterarReceita(UUID id, SalvarLancamentoComando comando) {
		Receita receita = lancamentos.buscarReceita(id).orElseThrow(LancamentoNaoEncontradoException::receita);
		DadosLancamento anteriores = dados(receita);
		if (receita.alterar(comando.descricao(), valor(comando), comando.data(), hoje())) {
			receita = lancamentos.gravar(receita);
			publicarAlteracao(receita, TipoLancamento.RECEITA, anteriores);
		}
		return DadosDoLancamento.de(receita);
	}

	/**
	 * @throws LancamentoNaoEncontradoException se não existir ou for de outro escritório
	 * @throws LancamentoDePagamentoException se foi gerada por um pagamento
	 */
	@Transactional
	public void excluirReceita(UUID id) {
		Receita receita = lancamentos.buscarReceita(id).orElseThrow(LancamentoNaoEncontradoException::receita);
		receita.exigirAvulso();
		lancamentos.excluir(receita);
		publicarExclusao(receita, TipoLancamento.RECEITA);
	}

	// ------------------------------------------------------------------ despesas

	/** @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido */
	@Transactional
	public DadosDoLancamento registrarDespesa(SalvarLancamentoComando comando) {
		Despesa despesa = lancamentos.gravar(Despesa.avulsa(comando.descricao(), valor(comando), comando.data(),
				hoje()));
		publicarRegistro(despesa, TipoLancamento.DESPESA);
		return DadosDoLancamento.de(despesa);
	}

	/**
	 * @throws LancamentoNaoEncontradoException se não existir ou for de outro escritório
	 * @throws LancamentoDePagamentoException se foi gerada por um pagamento
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 */
	@Transactional
	public DadosDoLancamento alterarDespesa(UUID id, SalvarLancamentoComando comando) {
		Despesa despesa = lancamentos.buscarDespesa(id).orElseThrow(LancamentoNaoEncontradoException::despesa);
		DadosLancamento anteriores = dados(despesa);
		if (despesa.alterar(comando.descricao(), valor(comando), comando.data(), hoje())) {
			despesa = lancamentos.gravar(despesa);
			publicarAlteracao(despesa, TipoLancamento.DESPESA, anteriores);
		}
		return DadosDoLancamento.de(despesa);
	}

	/**
	 * @throws LancamentoNaoEncontradoException se não existir ou for de outro escritório
	 * @throws LancamentoDePagamentoException se foi gerada por um pagamento
	 */
	@Transactional
	public void excluirDespesa(UUID id) {
		Despesa despesa = lancamentos.buscarDespesa(id).orElseThrow(LancamentoNaoEncontradoException::despesa);
		despesa.exigirAvulso();
		lancamentos.excluir(despesa);
		publicarExclusao(despesa, TipoLancamento.DESPESA);
	}

	// ----------------------------------------------------------------- apoio

	private static Dinheiro valor(SalvarLancamentoComando comando) {
		return Valores.dinheiro(comando.valor(), "do lançamento");
	}

	private LocalDate hoje() {
		return Conta.hoje(relogio);
	}

	private static DadosLancamento dados(Lancamento lancamento) {
		return new DadosLancamento(lancamento.getDescricao(), lancamento.getValor().toString(),
				lancamento.getData().toString());
	}

	private void publicarRegistro(Lancamento lancamento, TipoLancamento tipo) {
		eventos.publishEvent(new LancamentoRegistradoEvent(tenantContext.tenantAtual(), lancamento.getId(), tipo,
				dados(lancamento), tenantContext.usuarioAtual(), relogio.instant()));
	}

	private void publicarAlteracao(Lancamento lancamento, TipoLancamento tipo, DadosLancamento anteriores) {
		eventos.publishEvent(new LancamentoAlteradoEvent(tenantContext.tenantAtual(), lancamento.getId(), tipo,
				anteriores, dados(lancamento), tenantContext.usuarioAtual(), relogio.instant()));
	}

	private void publicarExclusao(Lancamento lancamento, TipoLancamento tipo) {
		eventos.publishEvent(new LancamentoExcluidoEvent(tenantContext.tenantAtual(), lancamento.getId(), tipo,
				dados(lancamento), tenantContext.usuarioAtual(), relogio.instant()));
	}

}
