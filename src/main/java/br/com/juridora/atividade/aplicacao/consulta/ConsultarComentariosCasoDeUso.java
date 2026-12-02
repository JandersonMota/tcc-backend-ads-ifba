package br.com.juridora.atividade.aplicacao.consulta;

import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.AtividadeNaoEncontradaException;
import br.com.juridora.atividade.dominio.modelo.ComentarioNaoEncontradoException;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import br.com.juridora.atividade.dominio.repositorio.ComentarioRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lista e detalha os comentários de uma atividade (HU29), do mais antigo para o mais recente.
 * Atividade inexistente ou de outro escritório responde 404 (RN02).
 */
@Service
public class ConsultarComentariosCasoDeUso {

	private final AtividadeRepositorio atividades;

	private final ComentarioRepositorio comentarios;

	ConsultarComentariosCasoDeUso(AtividadeRepositorio atividades, ComentarioRepositorio comentarios) {
		this.atividades = atividades;
		this.comentarios = comentarios;
	}

	/** @throws AtividadeNaoEncontradaException se a atividade não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public Page<DadosDoComentario> listar(UUID atividadeId, Pageable pagina) {
		exigirAtividade(atividadeId);
		return comentarios.listar(atividadeId, pagina).map(DadosDoComentario::de);
	}

	/**
	 * @throws AtividadeNaoEncontradaException se a atividade não existir ou for de outro escritório
	 * @throws ComentarioNaoEncontradoException se o comentário não for dessa atividade
	 */
	@Transactional(readOnly = true)
	public DadosDoComentario buscar(UUID atividadeId, UUID comentarioId) {
		exigirAtividade(atividadeId);
		return comentarios.buscar(atividadeId, comentarioId).map(DadosDoComentario::de)
				.orElseThrow(ComentarioNaoEncontradoException::new);
	}

	private void exigirAtividade(UUID atividadeId) {
		if (atividades.buscar(atividadeId).isEmpty()) {
			throw new AtividadeNaoEncontradaException();
		}
	}

}
