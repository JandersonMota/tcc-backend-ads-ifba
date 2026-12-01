package br.com.juridora.financeiro.dominio.repositorio;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Despesa;
import br.com.juridora.financeiro.dominio.modelo.Receita;

/**
 * Porta de persistência das receitas e despesas (RN19). Tudo roda no escritório da execução. A
 * receita ou a despesa de um pagamento sai junto com ele no banco ({@code ON DELETE CASCADE}), no
 * estorno.
 */
public interface LancamentoRepositorio {

	Receita gravar(Receita receita);

	Despesa gravar(Despesa despesa);

	Optional<Receita> receitaDoPagamento(UUID pagamentoId);

	Optional<Despesa> despesaDoPagamento(UUID pagamentoId);

}
