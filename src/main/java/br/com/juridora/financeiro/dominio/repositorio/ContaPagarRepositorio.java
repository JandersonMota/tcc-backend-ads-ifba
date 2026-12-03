package br.com.juridora.financeiro.dominio.repositorio;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.FiltroContas;
import br.com.juridora.financeiro.dominio.modelo.TotaisEmAberto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Porta de persistência das contas a pagar (HU23). Tudo roda no escritório da execução (tenant do
 * token, {@code @TenantId} e RLS): conta de outro escritório não é encontrada.
 */
public interface ContaPagarRepositorio {

	/**
	 * Grava uma conta nova ou as alterações de uma existente (carregada nesta transação), com os
	 * pagamentos novos, que ganham o ID.
	 */
	ContaPagar gravar(ContaPagar conta);

	Optional<ContaPagar> buscar(UUID id);

	/** Busca travando a conta ({@code FOR UPDATE}) até o fim da transação, para alterá-la. */
	Optional<ContaPagar> buscarParaAlterar(UUID id);

	/** @param hoje para separar as abertas das atrasadas */
	Page<ContaPagar> listar(FiltroContas filtro, LocalDate hoje, Pageable pagina);

	/** Apaga a conta imediatamente. */
	void excluir(ContaPagar conta);

	/** Grava as contas novas de uma vez (parcelas, HU31); os IDs e as colunas de controle já voltam preenchidos. */
	List<ContaPagar> gravarNovas(List<ContaPagar> contas);

	/** As parcelas do parcelamento, da primeira à última (HU31). */
	List<ContaPagar> doParcelamento(UUID parcelamentoId);

	/** Como {@link #doParcelamento}, travando as parcelas ({@code FOR UPDATE}) até o fim da transação. */
	List<ContaPagar> doParcelamentoParaAlterar(UUID parcelamentoId);

	/** Apaga as contas imediatamente. */
	void excluirTodas(List<ContaPagar> contas);

	/** Saldos das contas abertas, com o das atrasadas (dashboard, HU26). */
	TotaisEmAberto totaisEmAberto(LocalDate hoje);

	/** As primeiras contas abertas com vencimento até {@code ate} (inclusive as atrasadas), do vencimento mais antigo. */
	List<ContaPagar> abertasVencendoAte(LocalDate ate, int limite);

	/**
	 * O que falta pagar das contas abertas que vencem no período, por dia de vencimento; só os dias
	 * com conta (fluxo de caixa previsto, HU32).
	 */
	Map<LocalDate, Dinheiro> emAbertoPorVencimento(LocalDate de, LocalDate ate);

	/** O que falta pagar das contas abertas com vencimento antes do dia informado (HU32). */
	Dinheiro emAbertoAntesDe(LocalDate data);

}
