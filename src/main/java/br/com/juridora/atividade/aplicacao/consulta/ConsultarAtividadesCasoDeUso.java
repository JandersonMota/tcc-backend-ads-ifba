package br.com.juridora.atividade.aplicacao.consulta;

import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.AtividadeNaoEncontradaException;
import br.com.juridora.atividade.dominio.modelo.FiltroAtividades;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lista e detalha as atividades do escritório (HU18); atividade de outro escritório responde 404 (RN02). */
@Service
public class ConsultarAtividadesCasoDeUso {

	private final AtividadeRepositorio atividades;

	ConsultarAtividadesCasoDeUso(AtividadeRepositorio atividades) {
		this.atividades = atividades;
	}

	@Transactional(readOnly = true)
	public Page<DadosDaAtividade> listar(FiltroAtividades filtro, Pageable pagina) {
		return atividades.listar(filtro, pagina).map(DadosDaAtividade::de);
	}

	/**
	 * O usuário é o responsável pela atividade? Atividade inexistente ou de outro escritório: não
	 * (HU20, controle de acesso da mudança de status).
	 */
	@Transactional(readOnly = true)
	public boolean ehResponsavel(UUID atividadeId, UUID usuarioId) {
		return usuarioId != null && atividades.buscar(atividadeId)
				.map(atividade -> usuarioId.equals(atividade.getResponsavelId())).orElse(false);
	}

	/** @throws AtividadeNaoEncontradaException se não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public DadosDaAtividade buscar(UUID id) {
		return atividades.buscar(id).map(DadosDaAtividade::de).orElseThrow(AtividadeNaoEncontradaException::new);
	}

}
