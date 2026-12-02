package br.com.juridora.auditoria.aplicacao;

import java.util.UUID;

import br.com.juridora.atividade.AtividadeApi;
import br.com.juridora.auditoria.dominio.EntidadeAuditada;
import br.com.juridora.auditoria.dominio.FiltroAuditoria;
import br.com.juridora.auditoria.dominio.RegistroAuditoria;
import br.com.juridora.auditoria.dominio.RegistroAuditoriaRepositorio;
import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Histórico de alterações de uma atividade (HU29, RF23), lido do registro de auditoria (decisão
 * do autor em 02/12/2026): os registros da entidade {@code ATIVIDADE} com o ID dela, do mais
 * recente para o mais antigo, inclusive os comentários. A permissão ({@code ATIVIDADE_VISUALIZAR})
 * é exigida no controller; a atividade precisa existir no escritório ({@link AtividadeApi}).
 * <p>
 * A auditoria grava depois do commit, então uma mudança pode levar alguns instantes para aparecer.
 */
@Service
public class ConsultarHistoricoDaAtividadeServico {

	private final RegistroAuditoriaRepositorio registros;

	private final AtividadeApi atividadeApi;

	ConsultarHistoricoDaAtividadeServico(RegistroAuditoriaRepositorio registros, AtividadeApi atividadeApi) {
		this.registros = registros;
		this.atividadeApi = atividadeApi;
	}

	/** @throws RecursoNaoEncontradoException se a atividade não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public Page<RegistroAuditoria> consultar(UUID atividadeId, Pageable pagina) {
		if (!atividadeApi.existe(atividadeId)) {
			throw new AtividadeDoHistoricoNaoEncontradaException();
		}
		return registros.consultar(
				new FiltroAuditoria(EntidadeAuditada.ATIVIDADE, atividadeId, null, null, null, null), pagina);
	}

	/** Mesmo {@code type} da atividade não encontrada no módulo atividade (404). */
	static class AtividadeDoHistoricoNaoEncontradaException extends RecursoNaoEncontradoException {

		AtividadeDoHistoricoNaoEncontradaException() {
			super("atividade-nao-encontrada", "Atividade não encontrada.");
		}

	}

}
