package br.com.juridora.financeiro.dominio.repositorio;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Categoria;
import br.com.juridora.financeiro.dominio.modelo.CentroCusto;
import br.com.juridora.financeiro.dominio.modelo.NomeDeCategoriaJaUsadoException;
import br.com.juridora.financeiro.dominio.modelo.NomeDeCentroCustoJaUsadoException;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;

/**
 * Porta de persistência das categorias e dos centros de custo (HU31). Tudo roda no escritório da
 * execução: registro de outro escritório não é encontrado.
 */
public interface ClassificacaoRepositorio {

	// ---------------------------------------------------------------- categorias

	/** @throws NomeDeCategoriaJaUsadoException se já houver categoria do tipo com o nome */
	Categoria gravar(Categoria categoria);

	Optional<Categoria> buscarCategoria(UUID id);

	/** Busca travando a categoria ({@code FOR UPDATE}) até o fim da transação, para excluí-la. */
	Optional<Categoria> buscarCategoriaParaAlterar(UUID id);

	/** Busca travando a categoria para leitura ({@code FOR SHARE}): não é excluída enquanto é vinculada. */
	Optional<Categoria> buscarCategoriaParaVincular(UUID id);

	/** Por nome (e tipo, no mesmo nome); {@code tipo} nulo traz as dos dois tipos. */
	List<Categoria> listarCategorias(TipoCategoria tipo);

	/** {@code true} se alguma conta, receita ou despesa usa a categoria. */
	boolean categoriaEmUso(UUID id);

	/** Apaga a categoria imediatamente. */
	void excluir(Categoria categoria);

	// ---------------------------------------------------------- centros de custo

	/** @throws NomeDeCentroCustoJaUsadoException se já houver centro de custo com o nome */
	CentroCusto gravar(CentroCusto centroCusto);

	Optional<CentroCusto> buscarCentroCusto(UUID id);

	/** Busca travando o centro de custo ({@code FOR UPDATE}) até o fim da transação, para excluí-lo. */
	Optional<CentroCusto> buscarCentroCustoParaAlterar(UUID id);

	/** Busca travando o centro de custo para leitura ({@code FOR SHARE}): não é excluído enquanto é vinculado. */
	Optional<CentroCusto> buscarCentroCustoParaVincular(UUID id);

	/** Por nome. */
	List<CentroCusto> listarCentrosCusto();

	/** {@code true} se alguma conta, receita ou despesa usa o centro de custo. */
	boolean centroCustoEmUso(UUID id);

	/** Apaga o centro de custo imediatamente. */
	void excluir(CentroCusto centroCusto);

}
