package br.com.juridora.documento.adaptador.saida.persistencia;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.documento.dominio.Documento;
import br.com.juridora.documento.dominio.TipoVinculo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Documento}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringDocumentoRepositorio extends JpaRepository<Documento, UUID> {

	Optional<Documento> findByIdAndVinculoAndVinculoId(UUID id, TipoVinculo vinculo, UUID vinculoId);

	@Query(value = "select d from Documento d where d.vinculo = :vinculo and d.vinculoId = :vinculoId "
			+ "order by d.createdAt desc, d.id desc",
			countQuery = "select count(d) from Documento d where d.vinculo = :vinculo and d.vinculoId = :vinculoId")
	Page<Documento> listar(TipoVinculo vinculo, UUID vinculoId, Pageable pagina);

	List<Documento> findByVinculoAndVinculoId(TipoVinculo vinculo, UUID vinculoId);

	@Query("select coalesce(sum(d.tamanho), 0) from Documento d")
	long somarTamanhos();

}
