package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Receita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Spring Data de {@link Receita}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringReceitaRepositorio extends JpaRepository<Receita, UUID>, JpaSpecificationExecutor<Receita> {

	Optional<Receita> findByPagamentoId(UUID pagamentoId);

}
