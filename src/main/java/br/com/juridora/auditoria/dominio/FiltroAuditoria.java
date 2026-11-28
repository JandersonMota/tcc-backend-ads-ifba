package br.com.juridora.auditoria.dominio;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;

/**
 * Filtros da consulta (HU12); todos opcionais. O período é fechado nas duas pontas.
 *
 * @throws ValidacaoException se {@code de} for depois de {@code ate}
 */
public record FiltroAuditoria(EntidadeAuditada entidade, UUID entidadeId, UUID usuarioId, AcaoAuditoria acao,
		Instant de, Instant ate) {

	public FiltroAuditoria {
		if (de != null && ate != null && de.isAfter(ate)) {
			throw new ValidacaoException("O início do período (de) deve ser anterior ao fim (ate).");
		}
	}

}
