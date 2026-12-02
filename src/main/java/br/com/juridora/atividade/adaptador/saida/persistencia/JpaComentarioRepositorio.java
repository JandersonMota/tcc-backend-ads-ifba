package br.com.juridora.atividade.adaptador.saida.persistencia;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.ComentarioAtividade;
import br.com.juridora.atividade.dominio.repositorio.ComentarioRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

/** Implementação JPA da porta {@link ComentarioRepositorio} (HU29); usa o índice {@code (tenant_id, atividade_id, created_at, id)}. */
@Repository
class JpaComentarioRepositorio implements ComentarioRepositorio {

	private final SpringComentarioRepositorio spring;

	JpaComentarioRepositorio(SpringComentarioRepositorio spring) {
		this.spring = spring;
	}

	@Override
	public ComentarioAtividade adicionar(ComentarioAtividade comentario) {
		// saveAndFlush: autor e momento (colunas de controle) já voltam preenchidos.
		return spring.saveAndFlush(comentario);
	}

	@Override
	public Optional<ComentarioAtividade> buscar(UUID atividadeId, UUID comentarioId) {
		return spring.findByIdAndAtividadeId(comentarioId, atividadeId);
	}

	@Override
	public Page<ComentarioAtividade> listar(UUID atividadeId, Pageable pagina) {
		// Ordem fixa (mais antigo primeiro); a ordenação pedida é ignorada.
		return spring.findByAtividadeIdOrderByCreatedAtAscIdAsc(atividadeId,
				PageRequest.of(pagina.getPageNumber(), pagina.getPageSize()));
	}

}
