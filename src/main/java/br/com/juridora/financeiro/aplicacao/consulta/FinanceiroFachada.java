package br.com.juridora.financeiro.aplicacao.consulta;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import br.com.juridora.financeiro.ContaPendente;
import br.com.juridora.financeiro.FinanceiroApi;
import br.com.juridora.financeiro.PendenciasDeContas;
import br.com.juridora.financeiro.ResumoFinanceiro;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import br.com.juridora.financeiro.dominio.modelo.StatusConta;
import br.com.juridora.financeiro.dominio.modelo.TotaisEmAberto;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContratoRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.LancamentoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementa a {@link FinanceiroApi} (HU26). Receitas e despesas já incluem as geradas pelos
 * pagamentos (RN19); por isso o resumo não soma os pagamentos de novo.
 */
@Service
class FinanceiroFachada implements FinanceiroApi {

	private final LancamentoRepositorio lancamentos;

	private final ContaReceberRepositorio contasReceber;

	private final ContaPagarRepositorio contasPagar;

	private final ContratoRepositorio contratos;

	FinanceiroFachada(LancamentoRepositorio lancamentos, ContaReceberRepositorio contasReceber,
			ContaPagarRepositorio contasPagar, ContratoRepositorio contratos) {
		this.lancamentos = lancamentos;
		this.contasReceber = contasReceber;
		this.contasPagar = contasPagar;
		this.contratos = contratos;
	}

	@Override
	@Transactional(readOnly = true)
	public boolean contratoExiste(UUID contratoId) {
		return contratoId != null && contratos.buscar(contratoId).isPresent();
	}

	@Override
	@Transactional
	public boolean travarContratoParaVinculo(UUID contratoId) {
		return contratoId != null && contratos.buscarParaVincular(contratoId).isPresent();
	}

	@Override
	@Transactional(readOnly = true)
	public ResumoFinanceiro resumo(LocalDate de, LocalDate ate, LocalDate hoje) {
		return new ResumoFinanceiro(lancamentos.somarReceitas(de, ate).valor(),
				lancamentos.somarDespesas(de, ate).valor(), pendencias(contasReceber.totaisEmAberto(hoje)),
				pendencias(contasPagar.totaisEmAberto(hoje)));
	}

	@Override
	@Transactional(readOnly = true)
	public List<ContaPendente> contasPendentes(LocalDate vencimentoAte, LocalDate hoje, int limite) {
		// As primeiras de cada tipo bastam para achar as primeiras das duas juntas.
		Stream<ContaPendente> receber = contasReceber.abertasVencendoAte(vencimentoAte, limite).stream()
				.map(conta -> pendente(conta, hoje));
		Stream<ContaPendente> pagar = contasPagar.abertasVencendoAte(vencimentoAte, limite).stream()
				.map(conta -> pendente(conta, hoje));
		return Stream.concat(receber, pagar)
				.sorted(Comparator.comparing(ContaPendente::vencimento).thenComparing(ContaPendente::tipo)
						.thenComparing(ContaPendente::id))
				.limit(limite)
				.toList();
	}

	private static PendenciasDeContas pendencias(TotaisEmAberto totais) {
		return new PendenciasDeContas(totais.contas(), totais.emAberto().valor(), totais.atrasadas(),
				totais.atrasado().valor());
	}

	private static ContaPendente pendente(ContaReceber conta, LocalDate hoje) {
		return new ContaPendente(conta.getId(), TipoConta.RECEBER, conta.getDescricao(), conta.getClienteId(), null,
				conta.saldo().valor(), conta.getVencimento(), conta.situacao(hoje) == StatusConta.ATRASADA);
	}

	private static ContaPendente pendente(ContaPagar conta, LocalDate hoje) {
		return new ContaPendente(conta.getId(), TipoConta.PAGAR, conta.getDescricao(), null, conta.getFornecedor(),
				conta.saldo().valor(), conta.getVencimento(), conta.situacao(hoje) == StatusConta.ATRASADA);
	}

}
