package br.com.juridora.financeiro;

import java.time.LocalDate;
import java.util.List;

/**
 * API pública do módulo financeiro (HU26). Só leitura; tudo roda no escritório da execução (tenant
 * do token e RLS) e participa da transação de quem chama. Quem chama confere a permissão
 * {@code FINANCEIRO_VISUALIZAR}.
 */
public interface FinanceiroApi {

	/**
	 * Receitas e despesas do período e os saldos das contas abertas.
	 *
	 * @param de   primeiro dia do período, inclusive
	 * @param ate  último dia do período, inclusive
	 * @param hoje o dia de hoje no fuso do escritório: conta com vencimento antes dele está atrasada
	 */
	ResumoFinanceiro resumo(LocalDate de, LocalDate ate, LocalDate hoje);

	/**
	 * As primeiras contas abertas, a receber e a pagar, atrasadas ou com vencimento até
	 * {@code vencimentoAte}, do vencimento mais antigo para o mais recente.
	 */
	List<ContaPendente> contasPendentes(LocalDate vencimentoAte, LocalDate hoje, int limite);

}
