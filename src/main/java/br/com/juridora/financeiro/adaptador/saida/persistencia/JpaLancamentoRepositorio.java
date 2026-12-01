package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Despesa;
import br.com.juridora.financeiro.dominio.modelo.Receita;
import br.com.juridora.financeiro.dominio.repositorio.LancamentoRepositorio;
import org.springframework.stereotype.Repository;

/** Implementação JPA da porta {@link LancamentoRepositorio} (RN19, HU24). */
@Repository
class JpaLancamentoRepositorio implements LancamentoRepositorio {

	private final SpringReceitaRepositorio receitas;

	private final SpringDespesaRepositorio despesas;

	JpaLancamentoRepositorio(SpringReceitaRepositorio receitas, SpringDespesaRepositorio despesas) {
		this.receitas = receitas;
		this.despesas = despesas;
	}

	@Override
	public Receita gravar(Receita receita) {
		return receitas.saveAndFlush(receita);
	}

	@Override
	public Despesa gravar(Despesa despesa) {
		return despesas.saveAndFlush(despesa);
	}

	@Override
	public Optional<Receita> receitaDoPagamento(UUID pagamentoId) {
		return receitas.findByPagamentoId(pagamentoId);
	}

	@Override
	public Optional<Despesa> despesaDoPagamento(UUID pagamentoId) {
		return despesas.findByPagamentoId(pagamentoId);
	}

}
