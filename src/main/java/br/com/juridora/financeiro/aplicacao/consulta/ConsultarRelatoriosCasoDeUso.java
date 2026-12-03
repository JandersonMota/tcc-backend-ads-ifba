package br.com.juridora.financeiro.aplicacao.consulta;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.financeiro.dominio.modelo.Categoria;
import br.com.juridora.financeiro.dominio.modelo.CentroCusto;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.repositorio.ClassificacaoRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.LancamentoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Relatórios financeiros básicos do escritório (HU32, RF34), só leitura e sem tabela própria: o
 * fluxo de caixa (realizado e previsto) e as receitas e despesas por categoria e por centro de custo.
 * O realizado são as receitas e despesas, avulsas e geradas por pagamento (RN19); o previsto, o que
 * falta receber e pagar das contas abertas, pelo vencimento. Tudo do escritório da execução (RN02).
 * <p>
 * Decisões do autor em 03/12/2026: fluxo por dia ou por mês (padrão), com limite de linhas; período
 * padrão no ano atual (por mês) ou no mês atual (por dia e nos relatórios por classificação), no fuso
 * {@code America/Sao_Paulo}.
 */
@Service
public class ConsultarRelatoriosCasoDeUso {

	private final LancamentoRepositorio lancamentos;

	private final ContaReceberRepositorio contasReceber;

	private final ContaPagarRepositorio contasPagar;

	private final ClassificacaoRepositorio classificacoes;

	private final Clock relogio;

	ConsultarRelatoriosCasoDeUso(LancamentoRepositorio lancamentos, ContaReceberRepositorio contasReceber,
			ContaPagarRepositorio contasPagar, ClassificacaoRepositorio classificacoes, Clock relogio) {
		this.lancamentos = lancamentos;
		this.contasReceber = contasReceber;
		this.contasPagar = contasPagar;
		this.classificacoes = classificacoes;
		this.relogio = relogio;
	}

	/**
	 * @param dataDe      início do período; {@code null} = início do ano atual (por mês) ou do mês atual (por dia)
	 * @param dataAte     fim do período; {@code null} = fim do ano atual (por mês) ou do mês atual (por dia)
	 * @param agrupamento {@code null} = {@link AgrupamentoDoFluxo#MES}
	 * @throws ValidacaoException se o período terminar antes de começar ou passar do limite de linhas
	 */
	@Transactional(readOnly = true)
	public FluxoDeCaixa fluxoDeCaixa(LocalDate dataDe, LocalDate dataAte, AgrupamentoDoFluxo agrupamento) {
		AgrupamentoDoFluxo por = agrupamento == null ? AgrupamentoDoFluxo.MES : agrupamento;
		LocalDate hoje = Conta.hoje(relogio);
		LocalDate de = dataDe != null ? dataDe : por == AgrupamentoDoFluxo.MES ? hoje.withDayOfYear(1)
				: hoje.withDayOfMonth(1);
		LocalDate ate = dataAte != null ? dataAte : por == AgrupamentoDoFluxo.MES
				? YearMonth.of(hoje.getYear(), 12).atEndOfMonth() : YearMonth.from(hoje).atEndOfMonth();
		conferirPeriodo(de, ate);
		if (por.linhas(de, ate) > por.limite()) {
			throw new ValidacaoException("O fluxo de caixa " + (por == AgrupamentoDoFluxo.DIA
					? "por dia vai até " + por.limite() + " dias" : "por mês vai até " + por.limite() + " meses")
					+ "; reduza o período ou agrupe por mês.");
		}
		return FluxoDeCaixa.montar(de, ate, por,
				lancamentos.somarReceitasAntesDe(de).subtrair(lancamentos.somarDespesasAntesDe(de)),
				contasReceber.emAbertoAntesDe(de), contasPagar.emAbertoAntesDe(de),
				lancamentos.receitasPorDia(de, ate), lancamentos.despesasPorDia(de, ate),
				contasReceber.emAbertoPorVencimento(de, ate), contasPagar.emAbertoPorVencimento(de, ate));
	}

	/**
	 * @param dataDe  início do período; {@code null} = primeiro dia do mês atual
	 * @param dataAte fim do período; {@code null} = último dia do mês atual
	 * @throws ValidacaoException se o período terminar antes de começar
	 */
	@Transactional(readOnly = true)
	public RelatorioPorCategoria porCategoria(LocalDate dataDe, LocalDate dataAte) {
		LocalDate hoje = Conta.hoje(relogio);
		LocalDate de = dataDe != null ? dataDe : hoje.withDayOfMonth(1);
		LocalDate ate = dataAte != null ? dataAte : YearMonth.from(hoje).atEndOfMonth();
		conferirPeriodo(de, ate);
		Map<UUID, String> nomes = classificacoes.listarCategorias(null).stream()
				.collect(Collectors.toMap(Categoria::getId, Categoria::getNome));
		return new RelatorioPorCategoria(de, ate,
				RelatorioPorCategoria.grupo(lancamentos.receitasPorCategoria(de, ate), nomes),
				RelatorioPorCategoria.grupo(lancamentos.despesasPorCategoria(de, ate), nomes));
	}

	/**
	 * @param dataDe  início do período; {@code null} = primeiro dia do mês atual
	 * @param dataAte fim do período; {@code null} = último dia do mês atual
	 * @throws ValidacaoException se o período terminar antes de começar
	 */
	@Transactional(readOnly = true)
	public RelatorioPorCentroCusto porCentroCusto(LocalDate dataDe, LocalDate dataAte) {
		LocalDate hoje = Conta.hoje(relogio);
		LocalDate de = dataDe != null ? dataDe : hoje.withDayOfMonth(1);
		LocalDate ate = dataAte != null ? dataAte : YearMonth.from(hoje).atEndOfMonth();
		conferirPeriodo(de, ate);
		Map<UUID, String> nomes = classificacoes.listarCentrosCusto().stream()
				.collect(Collectors.toMap(CentroCusto::getId, CentroCusto::getNome));
		return RelatorioPorCentroCusto.montar(de, ate, lancamentos.receitasPorCentroCusto(de, ate),
				lancamentos.despesasPorCentroCusto(de, ate), nomes);
	}

	private static void conferirPeriodo(LocalDate de, LocalDate ate) {
		if (de.isAfter(ate)) {
			throw new ValidacaoException("O período do relatório termina antes de começar (dataDe depois de dataAte).");
		}
	}

}
