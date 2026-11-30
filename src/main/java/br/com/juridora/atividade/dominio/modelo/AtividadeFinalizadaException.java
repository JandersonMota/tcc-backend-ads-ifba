package br.com.juridora.atividade.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * A atividade está concluída ou cancelada e não pode ser delegada (HU19). Concluída pode ser
 * reaberta e então delegada (RN15, HU20); cancelada é final.
 */
public class AtividadeFinalizadaException extends RegraNegocioException {

	public AtividadeFinalizadaException(StatusAtividade status) {
		super("atividade-finalizada", status == StatusAtividade.CANCELADA
				? "A atividade está cancelada e não pode ser delegada."
				: "A atividade está concluída. Reabra-a para delegá-la.");
	}

}
