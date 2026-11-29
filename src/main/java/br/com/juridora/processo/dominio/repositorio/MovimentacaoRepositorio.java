package br.com.juridora.processo.dominio.repositorio;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Movimentacao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Porta de persistência das movimentações (HU16). Tudo roda no escritório da execução (tenant do
 * token, {@code @TenantId} e RLS).
 */
public interface MovimentacaoRepositorio {

	/** Grava uma movimentação nova ou as alterações de uma existente. */
	Movimentacao gravar(Movimentacao movimentacao);

	/** A movimentação, se for do processo informado. */
	Optional<Movimentacao> buscar(UUID processoId, UUID id);

	/**
	 * Linha do tempo do processo: da data mais recente para a mais antiga e, na mesma data, da
	 * registrada por último para a primeira. A ordenação de {@code pagina} é ignorada.
	 */
	Page<Movimentacao> listar(UUID processoId, Pageable pagina);

	/** Apaga a movimentação imediatamente. */
	void excluir(Movimentacao movimentacao);

}
