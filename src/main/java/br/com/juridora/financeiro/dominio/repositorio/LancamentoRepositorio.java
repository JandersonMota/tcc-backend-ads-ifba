package br.com.juridora.financeiro.dominio.repositorio;

import java.time.LocalDate;
import java.util.Collection;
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

}
