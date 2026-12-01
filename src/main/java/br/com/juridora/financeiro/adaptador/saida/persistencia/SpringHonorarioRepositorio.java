package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Honorario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Spring Data de {@link Honorario}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringHonorarioRepositorio extends JpaRepository<Honorario, UUID>, JpaSpecificationExecutor<Honorario> {

	boolean existsByClienteId(UUID clienteId);

	boolean existsByProcessoId(UUID processoId);

}
