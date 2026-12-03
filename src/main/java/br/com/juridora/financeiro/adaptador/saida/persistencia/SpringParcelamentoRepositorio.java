package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Parcelamento;
import br.com.juridora.financeiro.dominio.modelo.TipoParcelamento;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Spring Data de {@link Parcelamento}; filtrado pelo tenant da sessão ({@code @TenantId}) e pelo RLS. */
interface SpringParcelamentoRepositorio extends JpaRepository<Parcelamento, UUID> {

	Optional<Parcelamento> findByIdAndTipo(UUID id, TipoParcelamento tipo);

	/** {@code SELECT ... FOR UPDATE}. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from Parcelamento p where p.id = :id and p.tipo = :tipo")
	Optional<Parcelamento> buscarComTravaDeEscrita(UUID id, TipoParcelamento tipo);

}
