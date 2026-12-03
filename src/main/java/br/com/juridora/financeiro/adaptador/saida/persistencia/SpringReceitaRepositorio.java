package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Receita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Receita}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringReceitaRepositorio extends JpaRepository<Receita, UUID>, JpaSpecificationExecutor<Receita> {

	Optional<Receita> findByPagamentoId(UUID pagamentoId);

	boolean existsByCategoriaId(UUID categoriaId);

	boolean existsByCentroCustoId(UUID centroCustoId);

	/** Leva a classificação da conta às receitas geradas pelos pagamentos dela (HU31). */
	@Modifying(flushAutomatically = true)
	@Query("""
			update Receita r set r.categoriaId = :categoriaId, r.centroCustoId = :centroCustoId
			where r.pagamentoId in :pagamentoIds""")
	int classificarDosPagamentos(Collection<UUID> pagamentoIds, UUID categoriaId, UUID centroCustoId);

	@Query("select coalesce(sum(r.valor), 0) from Receita r where r.data between :de and :ate")
	BigDecimal somarNoPeriodo(LocalDate de, LocalDate ate);

}
