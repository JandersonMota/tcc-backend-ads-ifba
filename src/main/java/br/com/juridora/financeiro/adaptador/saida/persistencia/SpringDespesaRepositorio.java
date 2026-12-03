package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Despesa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Despesa}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringDespesaRepositorio extends JpaRepository<Despesa, UUID>, JpaSpecificationExecutor<Despesa> {

	Optional<Despesa> findByPagamentoId(UUID pagamentoId);

	boolean existsByCategoriaId(UUID categoriaId);

	boolean existsByCentroCustoId(UUID centroCustoId);

	/** Leva a classificação da conta às despesas geradas pelos pagamentos dela (HU31). */
	@Modifying(flushAutomatically = true)
	@Query("""
			update Despesa d set d.categoriaId = :categoriaId, d.centroCustoId = :centroCustoId
			where d.pagamentoId in :pagamentoIds""")
	int classificarDosPagamentos(Collection<UUID> pagamentoIds, UUID categoriaId, UUID centroCustoId);

	@Query("select coalesce(sum(d.valor), 0) from Despesa d where d.data between :de and :ate")
	BigDecimal somarNoPeriodo(LocalDate de, LocalDate ate);

	@Query("select coalesce(sum(d.valor), 0) from Despesa d where d.data < :data")
	BigDecimal somarAntesDe(LocalDate data);

	/** Linhas {@code [data, soma]} dos dias do período que têm despesa (HU32). */
	@Query("select d.data, sum(d.valor) from Despesa d where d.data between :de and :ate group by d.data")
	List<Object[]> somarPorDia(LocalDate de, LocalDate ate);

	/** Linhas {@code [categoriaId, soma]} do período; a categoria nula junta as sem categoria (HU32). */
	@Query("""
			select d.categoriaId, sum(d.valor) from Despesa d
			where d.data between :de and :ate group by d.categoriaId""")
	List<Object[]> somarPorCategoria(LocalDate de, LocalDate ate);

	/** Linhas {@code [centroCustoId, soma]} do período; o centro nulo junta os sem centro de custo (HU32). */
	@Query("""
			select d.centroCustoId, sum(d.valor) from Despesa d
			where d.data between :de and :ate group by d.centroCustoId""")
	List<Object[]> somarPorCentroCusto(LocalDate de, LocalDate ate);

}
