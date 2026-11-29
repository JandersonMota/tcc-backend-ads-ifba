package br.com.juridora.processo.adaptador.saida.persistencia;

import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Processo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Spring Data de {@link Processo}; filtrado pelo tenant da sessão ({@code @TenantId}). */
interface SpringProcessoRepositorio extends JpaRepository<Processo, UUID>, JpaSpecificationExecutor<Processo> {
}
