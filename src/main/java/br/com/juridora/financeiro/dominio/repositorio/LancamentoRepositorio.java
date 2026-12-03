package br.com.juridora.financeiro.dominio.repositorio;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Classificacao;
import br.com.juridora.financeiro.dominio.modelo.Despesa;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.FiltroLancamentos;
import br.com.juridora.financeiro.dominio.modelo.Receita;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Porta de persistência das receitas e despesas (RN19, HU25). Tudo roda no escritório da execução:
 * lançamento de outro escritório não é encontrado. O lançamento de um pagamento sai junto com ele
 * no banco ({@code ON DELETE CASCADE}), no estorno.
 */
public interface LancamentoRepositorio {

	Receita gravar(Receita receita);

	Despesa gravar(Despesa despesa);

	Optional<Receita> buscarReceita(UUID id);

	Optional<Despesa> buscarDespesa(UUID id);

	Page<Receita> listarReceitas(FiltroLancamentos filtro, Pageable pagina);

	Page<Despesa> listarDespesas(FiltroLancamentos filtro, Pageable pagina);

	/** Apaga a receita imediatamente. */
	void excluir(Receita receita);

	/** Apaga a despesa imediatamente. */
	void excluir(Despesa despesa);

	Optional<Receita> receitaDoPagamento(UUID pagamentoId);

	Optional<Despesa> despesaDoPagamento(UUID pagamentoId);

	/** Dá às receitas geradas pelos pagamentos a classificação da conta (HU31). */
	void classificarReceitasDosPagamentos(Collection<UUID> pagamentoIds, Classificacao classificacao);

	/** Dá às despesas geradas pelos pagamentos a classificação da conta (HU31). */
	void classificarDespesasDosPagamentos(Collection<UUID> pagamentoIds, Classificacao classificacao);

	/** Soma das receitas (avulsas e geradas por pagamento) com data no período, inclusive (HU26). */
	Dinheiro somarReceitas(LocalDate de, LocalDate ate);

	/** Soma das despesas (avulsas e geradas por pagamento) com data no período, inclusive (HU26). */
	Dinheiro somarDespesas(LocalDate de, LocalDate ate);

	/** Soma das receitas com data antes do dia informado (saldo anterior do fluxo de caixa, HU32). */
	Dinheiro somarReceitasAntesDe(LocalDate data);

	/** Soma das despesas com data antes do dia informado (HU32). */
	Dinheiro somarDespesasAntesDe(LocalDate data);

	/** Receitas do período por dia; só os dias que têm receita (HU32). */
	Map<LocalDate, Dinheiro> receitasPorDia(LocalDate de, LocalDate ate);

	/** Despesas do período por dia; só os dias que têm despesa (HU32). */
	Map<LocalDate, Dinheiro> despesasPorDia(LocalDate de, LocalDate ate);

	/** Receitas do período por categoria; a chave nula junta as sem categoria (HU32). */
	Map<UUID, Dinheiro> receitasPorCategoria(LocalDate de, LocalDate ate);

	/** Despesas do período por categoria; a chave nula junta as sem categoria (HU32). */
	Map<UUID, Dinheiro> despesasPorCategoria(LocalDate de, LocalDate ate);

	/** Receitas do período por centro de custo; a chave nula junta as sem centro (HU32). */
	Map<UUID, Dinheiro> receitasPorCentroCusto(LocalDate de, LocalDate ate);

	/** Despesas do período por centro de custo; a chave nula junta as sem centro (HU32). */
	Map<UUID, Dinheiro> despesasPorCentroCusto(LocalDate de, LocalDate ate);

}
