package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link ContaReceber}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringContaReceberRepositorio
		extends JpaRepository<ContaReceber, UUID>, JpaSpecificationExecutor<ContaReceber> {

	boolean existsByClienteId(UUID clienteId);

	boolean existsByHonorarioId(UUID honorarioId);

	boolean existsByCategoriaId(UUID categoriaId);

	boolean existsByCentroCustoId(UUID centroCustoId);

	/** {@code SELECT ... FOR UPDATE}. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from ContaReceber c where c.id = :id")
	Optional<ContaReceber> buscarComTravaDeEscrita(UUID id);

	List<ContaReceber> findByParcelamentoIdOrderByParcela(UUID parcelamentoId);

	/** {@code SELECT ... FOR UPDATE} das parcelas (HU31). */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from ContaReceber c where c.parcelamentoId = :parcelamentoId order by c.parcela")
	List<ContaReceber> parcelasComTravaDeEscrita(UUID parcelamentoId);

	@Query("""
			select coalesce(sum(c.valor), 0) from ContaReceber c
			where c.honorarioId = :honorarioId
			  and c.status <> br.com.juridora.financeiro.dominio.modelo.StatusConta.CANCELADA""")
	BigDecimal somarDoHonorario(UUID honorarioId);

	@Query("""
			select coalesce(sum(c.valor), 0) from ContaReceber c
			where c.honorarioId = :honorarioId and c.id <> :exceto
			  and c.status <> br.com.juridora.financeiro.dominio.modelo.StatusConta.CANCELADA""")
	BigDecimal somarDoHonorarioExceto(UUID honorarioId, UUID exceto);

	/** Uma linha {@code [contas, valor, atrasadas, valor das atrasadas]} das contas abertas (HU26). */
	@Query("""
			select count(c), coalesce(sum(c.valor), 0),
			  count(case when c.vencimento < :hoje then 1 end),
			  coalesce(sum(case when c.vencimento < :hoje then c.valor end), 0)
			from ContaReceber c
			where c.status = br.com.juridora.financeiro.dominio.modelo.StatusConta.ABERTA""")
	List<Object[]> totaisDasAbertas(LocalDate hoje);

	/** Uma linha {@code [pago, pago das atrasadas]} das contas abertas (HU26). */
	@Query("""
			select coalesce(sum(p.valor), 0),
			  coalesce(sum(case when c.vencimento < :hoje then p.valor end), 0)
			from ContaReceber c join c.pagamentos p
			where c.status = br.com.juridora.financeiro.dominio.modelo.StatusConta.ABERTA""")
	List<Object[]> pagoDasAbertas(LocalDate hoje);

	@Query("""
			select c from ContaReceber c
			where c.status = br.com.juridora.financeiro.dominio.modelo.StatusConta.ABERTA and c.vencimento <= :ate
			order by c.vencimento, c.id""")
	List<ContaReceber> abertasVencendoAte(LocalDate ate, Pageable pagina);

	/** Linhas {@code [vencimento, valor]} das contas abertas que vencem no período (HU32). */
	@Query("""
			select c.vencimento, sum(c.valor) from ContaReceber c
			where c.status = br.com.juridora.financeiro.dominio.modelo.StatusConta.ABERTA
			  and c.vencimento between :de and :ate
			group by c.vencimento""")
	List<Object[]> valorDasAbertasPorVencimento(LocalDate de, LocalDate ate);

	/** Linhas {@code [vencimento, pago]} das contas abertas que vencem no período (HU32). */
	@Query("""
			select c.vencimento, sum(p.valor) from ContaReceber c join c.pagamentos p
			where c.status = br.com.juridora.financeiro.dominio.modelo.StatusConta.ABERTA
			  and c.vencimento between :de and :ate
			group by c.vencimento""")
	List<Object[]> pagoDasAbertasPorVencimento(LocalDate de, LocalDate ate);

	@Query("""
			select coalesce(sum(c.valor), 0) from ContaReceber c
			where c.status = br.com.juridora.financeiro.dominio.modelo.StatusConta.ABERTA and c.vencimento < :data""")
	BigDecimal valorDasAbertasAntesDe(LocalDate data);

	@Query("""
			select coalesce(sum(p.valor), 0) from ContaReceber c join c.pagamentos p
			where c.status = br.com.juridora.financeiro.dominio.modelo.StatusConta.ABERTA and c.vencimento < :data""")
	BigDecimal pagoDasAbertasAntesDe(LocalDate data);

}
