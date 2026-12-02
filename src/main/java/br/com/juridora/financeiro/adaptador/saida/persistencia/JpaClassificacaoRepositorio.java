package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import br.com.juridora.financeiro.dominio.modelo.Categoria;
import br.com.juridora.financeiro.dominio.modelo.CentroCusto;
import br.com.juridora.financeiro.dominio.modelo.NomeDeCategoriaJaUsadoException;
import br.com.juridora.financeiro.dominio.modelo.NomeDeCentroCustoJaUsadoException;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;
import br.com.juridora.financeiro.dominio.repositorio.ClassificacaoRepositorio;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

/**
 * Implementação JPA da porta {@link ClassificacaoRepositorio} (HU31). O uso é conferido nas contas
 * e nos lançamentos pelos índices {@code (tenant_id, categoria_id)} e
 * {@code (tenant_id, centro_custo_id)} (V23).
 */
@Repository
class JpaClassificacaoRepositorio implements ClassificacaoRepositorio {

	/** Índices únicos de nome por escritório, sem diferenciar maiúsculas (V23). */
	static final String RESTRICAO_NOME_DA_CATEGORIA = "ux_categoria_tenant_tipo_nome";

	static final String RESTRICAO_NOME_DO_CENTRO_CUSTO = "ux_centro_custo_tenant_nome";

	private final SpringCategoriaRepositorio categorias;

	private final SpringCentroCustoRepositorio centros;

	private final SpringContaReceberRepositorio contasReceber;

	private final SpringContaPagarRepositorio contasPagar;

	private final SpringReceitaRepositorio receitas;

	private final SpringDespesaRepositorio despesas;

	JpaClassificacaoRepositorio(SpringCategoriaRepositorio categorias, SpringCentroCustoRepositorio centros,
			SpringContaReceberRepositorio contasReceber, SpringContaPagarRepositorio contasPagar,
			SpringReceitaRepositorio receitas, SpringDespesaRepositorio despesas) {
		this.categorias = categorias;
		this.centros = centros;
		this.contasReceber = contasReceber;
		this.contasPagar = contasPagar;
		this.receitas = receitas;
		this.despesas = despesas;
	}

	// ---------------------------------------------------------------- categorias

	/** Grava já enviando ao banco, para traduzir a violação do nome único aqui. */
	@Override
	public Categoria gravar(Categoria categoria) {
		return gravando(() -> categorias.saveAndFlush(categoria), RESTRICAO_NOME_DA_CATEGORIA,
				NomeDeCategoriaJaUsadoException::new);
	}

	@Override
	public Optional<Categoria> buscarCategoria(UUID id) {
		return categorias.findById(id);
	}

	@Override
	public Optional<Categoria> buscarCategoriaParaAlterar(UUID id) {
		return categorias.buscarComTravaDeEscrita(id);
	}

	@Override
	public Optional<Categoria> buscarCategoriaParaVincular(UUID id) {
		return categorias.buscarComTravaDeLeitura(id);
	}

	@Override
	public List<Categoria> listarCategorias(TipoCategoria tipo) {
		return tipo == null ? categorias.findAllByOrderByNomeAscTipoAscIdAsc()
				: categorias.findAllByTipoOrderByNomeAscIdAsc(tipo);
	}

	@Override
	public boolean categoriaEmUso(UUID id) {
		return contasReceber.existsByCategoriaId(id) || contasPagar.existsByCategoriaId(id)
				|| receitas.existsByCategoriaId(id) || despesas.existsByCategoriaId(id);
	}

	@Override
	public void excluir(Categoria categoria) {
		categorias.delete(categoria);
		categorias.flush();
	}

	// ---------------------------------------------------------- centros de custo

	@Override
	public CentroCusto gravar(CentroCusto centroCusto) {
		return gravando(() -> centros.saveAndFlush(centroCusto), RESTRICAO_NOME_DO_CENTRO_CUSTO,
				NomeDeCentroCustoJaUsadoException::new);
	}

	@Override
	public Optional<CentroCusto> buscarCentroCusto(UUID id) {
		return centros.findById(id);
	}

	@Override
	public Optional<CentroCusto> buscarCentroCustoParaAlterar(UUID id) {
		return centros.buscarComTravaDeEscrita(id);
	}

	@Override
	public Optional<CentroCusto> buscarCentroCustoParaVincular(UUID id) {
		return centros.buscarComTravaDeLeitura(id);
	}

	@Override
	public List<CentroCusto> listarCentrosCusto() {
		return centros.findAllByOrderByNomeAscIdAsc();
	}

	@Override
	public boolean centroCustoEmUso(UUID id) {
		return contasReceber.existsByCentroCustoId(id) || contasPagar.existsByCentroCustoId(id)
				|| receitas.existsByCentroCustoId(id) || despesas.existsByCentroCustoId(id);
	}

	@Override
	public void excluir(CentroCusto centroCusto) {
		centros.delete(centroCusto);
		centros.flush();
	}

	// ----------------------------------------------------------------- apoio

	private static <T> T gravando(Supplier<T> gravacao, String restricao, Supplier<RuntimeException> conflito) {
		try {
			return gravacao.get();
		}
		catch (DataIntegrityViolationException excecao) {
			if (violou(excecao, restricao)) {
				throw conflito.get();
			}
			throw excecao;
		}
	}

	private static boolean violou(Throwable excecao, String restricao) {
		for (Throwable causa = excecao; causa != null; causa = causa.getCause()) {
			if (causa instanceof ConstraintViolationException violacao && violacao.getConstraintName() != null
					&& violacao.getConstraintName().toLowerCase(Locale.ROOT).contains(restricao)) {
				return true;
			}
		}
		return false;
	}

}
