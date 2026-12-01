package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Despesa;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data de {@link Despesa}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringDespesaRepositorio extends JpaRepository<Despesa, UUID> {

	Optional<Despesa> findByPagamentoId(UUID pagamentoId);

}
