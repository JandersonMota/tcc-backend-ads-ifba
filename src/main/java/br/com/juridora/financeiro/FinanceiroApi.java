package br.com.juridora.financeiro;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * API pública do módulo financeiro (HU26, HU33). Só leitura (além das travas de vínculo); tudo roda no escritório da execução (tenant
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

	/** O contrato existe no escritório (documentos, HU33)? De outro escritório: não. */
	boolean contratoExiste(UUID contratoId);

	/**
	 * Confere que o contrato existe e o trava para leitura ({@code FOR SHARE}) até o fim da transação
	 * de quem chama (documentos, HU33): enquanto o vínculo é gravado, ele não pode ser excluído.
	 *
	 * @return {@code false} se não existir ou for de outro escritório
	 */
	boolean travarContratoParaVinculo(UUID contratoId);

}
