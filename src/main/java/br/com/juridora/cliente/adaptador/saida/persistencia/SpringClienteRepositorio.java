package br.com.juridora.cliente.adaptador.saida.persistencia;

import java.util.UUID;

import br.com.juridora.cliente.dominio.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Spring Data de {@link Cliente}; filtrado pelo tenant da sessão ({@code @TenantId}). */
interface SpringClienteRepositorio extends JpaRepository<Cliente, UUID>, JpaSpecificationExecutor<Cliente> {

}
