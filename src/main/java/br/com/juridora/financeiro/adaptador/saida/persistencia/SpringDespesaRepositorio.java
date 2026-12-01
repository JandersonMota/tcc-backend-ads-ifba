package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Despesa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Despesa}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringDespesaRepositorio extends JpaRepository<Despesa, UUID>, JpaSpecificationExecutor<Despesa> {

	Optional<Despesa> findByPagamentoId(UUID pagamentoId);

	@Query("select coalesce(sum(d.valor), 0) from Despesa d where d.data between :de and :ate")
	BigDecimal somarNoPeriodo(LocalDate de, LocalDate ate);

}
