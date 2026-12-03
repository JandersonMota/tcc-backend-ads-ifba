package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Classificacao;
import br.com.juridora.financeiro.dominio.modelo.Despesa;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.FiltroLancamentos;
import br.com.juridora.financeiro.dominio.modelo.Lancamento;
import br.com.juridora.financeiro.dominio.modelo.OrigemLancamento;
import br.com.juridora.financeiro.dominio.modelo.Receita;
import br.com.juridora.financeiro.dominio.repositorio.LancamentoRepositorio;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

/**
 * Implementação JPA da porta {@link LancamentoRepositorio} (RN19, HU24, HU25). O filtro de período
 * usa o índice {@code (tenant_id, data)}.
 */
@Repository
class JpaLancamentoRepositorio implements LancamentoRepositorio {

	private final SpringReceitaRepositorio receitas;

	private final SpringDespesaRepositorio despesas;

	JpaLancamentoRepositorio(SpringReceitaRepositorio receitas, SpringDespesaRepositorio despesas) {
		this.receitas = receitas;
		this.despesas = despesas;
	}

	@Override
	public Dinheiro somarReceitas(LocalDate de, LocalDate ate) {
		return new Dinheiro(receitas.somarNoPeriodo(de, ate));
	}

	@Override
	public Dinheiro somarDespesas(LocalDate de, LocalDate ate) {
		return new Dinheiro(despesas.somarNoPeriodo(de, ate));
	}

	@Override
	public Dinheiro somarReceitasAntesDe(LocalDate data) {
		return new Dinheiro(receitas.somarAntesDe(data));
	}

	@Override
	public Dinheiro somarDespesasAntesDe(LocalDate data) {
		return new Dinheiro(despesas.somarAntesDe(data));
	}

	@Override
	public Map<LocalDate, Dinheiro> receitasPorDia(LocalDate de, LocalDate ate) {
		return Somas.porChave(receitas.somarPorDia(de, ate));
	}

	@Override
	public Map<LocalDate, Dinheiro> despesasPorDia(LocalDate de, LocalDate ate) {
		return Somas.porChave(despesas.somarPorDia(de, ate));
	}

	@Override
	public Map<UUID, Dinheiro> receitasPorCategoria(LocalDate de, LocalDate ate) {
		return Somas.porChave(receitas.somarPorCategoria(de, ate));
	}

	@Override
	public Map<UUID, Dinheiro> despesasPorCategoria(LocalDate de, LocalDate ate) {
		return Somas.porChave(despesas.somarPorCategoria(de, ate));
	}

	@Override
	public Map<UUID, Dinheiro> receitasPorCentroCusto(LocalDate de, LocalDate ate) {
		return Somas.porChave(receitas.somarPorCentroCusto(de, ate));
	}

	@Override
	public Map<UUID, Dinheiro> despesasPorCentroCusto(LocalDate de, LocalDate ate) {
		return Somas.porChave(despesas.somarPorCentroCusto(de, ate));
	}

	@Override
	public Receita gravar(Receita receita) {
		// saveAndFlush: as colunas de controle (quem registrou e quando) já voltam preenchidas.
		return receitas.saveAndFlush(receita);
	}

	@Override
	public Despesa gravar(Despesa despesa) {
		return despesas.saveAndFlush(despesa);
	}

	@Override
	public Optional<Receita> buscarReceita(UUID id) {
		return receitas.findById(id);
	}

	@Override
	public Optional<Despesa> buscarDespesa(UUID id) {
		return despesas.findById(id);
	}

	@Override
	public Page<Receita> listarReceitas(FiltroLancamentos filtro, Pageable pagina) {
		return receitas.findAll(especificacao(filtro), pagina);
	}

	@Override
	public Page<Despesa> listarDespesas(FiltroLancamentos filtro, Pageable pagina) {
		return despesas.findAll(especificacao(filtro), pagina);
	}

	@Override
	public void excluir(Receita receita) {
		receitas.delete(receita);
		receitas.flush();
	}

	@Override
	public void excluir(Despesa despesa) {
		despesas.delete(despesa);
		despesas.flush();
	}

	@Override
	public Optional<Receita> receitaDoPagamento(UUID pagamentoId) {
		return receitas.findByPagamentoId(pagamentoId);
	}

	@Override
	public Optional<Despesa> despesaDoPagamento(UUID pagamentoId) {
		return despesas.findByPagamentoId(pagamentoId);
	}

	@Override
	public void classificarReceitasDosPagamentos(Collection<UUID> pagamentoIds, Classificacao classificacao) {
		if (!pagamentoIds.isEmpty()) {
			receitas.classificarDosPagamentos(pagamentoIds, classificacao.categoriaId(),
					classificacao.centroCustoId());
		}
	}

	@Override
	public void classificarDespesasDosPagamentos(Collection<UUID> pagamentoIds, Classificacao classificacao) {
		if (!pagamentoIds.isEmpty()) {
			despesas.classificarDosPagamentos(pagamentoIds, classificacao.categoriaId(),
					classificacao.centroCustoId());
		}
	}

	private static <L extends Lancamento> Specification<L> especificacao(FiltroLancamentos filtro) {
		return (raiz, consulta, cb) -> {
			List<Predicate> condicoes = new ArrayList<>();
			if (filtro.dataDe() != null) {
				condicoes.add(cb.greaterThanOrEqualTo(raiz.get("data"), filtro.dataDe()));
			}
			if (filtro.dataAte() != null) {
				condicoes.add(cb.lessThanOrEqualTo(raiz.get("data"), filtro.dataAte()));
			}
			if (filtro.origem() == OrigemLancamento.AVULSA) {
				condicoes.add(cb.isNull(raiz.get("pagamentoId")));
			}
			else if (filtro.origem() == OrigemLancamento.PAGAMENTO) {
				condicoes.add(cb.isNotNull(raiz.get("pagamentoId")));
			}
			if (filtro.categoriaId() != null) {
				condicoes.add(cb.equal(raiz.get("categoriaId"), filtro.categoriaId()));
			}
			if (filtro.centroCustoId() != null) {
				condicoes.add(cb.equal(raiz.get("centroCustoId"), filtro.centroCustoId()));
			}
			return cb.and(condicoes.toArray(Predicate[]::new));
		};
	}

}
