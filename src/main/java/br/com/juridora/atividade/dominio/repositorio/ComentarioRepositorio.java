package br.com.juridora.atividade.dominio.repositorio;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.ComentarioAtividade;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Porta de persistência dos comentários das atividades (HU29). Só inclusão e leitura: o
 * comentário é imutável e sai com a atividade ({@code ON DELETE CASCADE}). Tudo roda no
 * escritório da execução (tenant do token e RLS).
 */
public interface ComentarioRepositorio {

	/** Grava o comentário novo, já com as colunas de controle (autor e momento). */
	ComentarioAtividade adicionar(ComentarioAtividade comentario);

	/** O comentário, se for da atividade informada. */
	Optional<ComentarioAtividade> buscar(UUID atividadeId, UUID comentarioId);

	/** Os comentários da atividade, do mais antigo para o mais recente. */
	Page<ComentarioAtividade> listar(UUID atividadeId, Pageable pagina);

}
