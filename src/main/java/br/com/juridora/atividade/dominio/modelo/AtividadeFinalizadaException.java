package br.com.juridora.atividade.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * A atividade está concluída ou cancelada e não pode ser delegada (HU19) nem editada (HU20).
 * Concluída pode ser reaberta e então mudar (RN15); cancelada é final. Excluir continua valendo.
 */
public class AtividadeFinalizadaException extends RegraNegocioException {

	/** @param operacao o particípio da operação recusada ({@code delegada}, {@code editada}) */
	public AtividadeFinalizadaException(StatusAtividade status, String operacao) {
		super("atividade-finalizada", status == StatusAtividade.CANCELADA
				? "A atividade está cancelada e não pode ser " + operacao + "."
				: "A atividade está concluída. Reabra-a para que possa ser " + operacao + ".");
	}

}
