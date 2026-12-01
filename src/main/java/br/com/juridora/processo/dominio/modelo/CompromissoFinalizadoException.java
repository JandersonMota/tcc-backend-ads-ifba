package br.com.juridora.processo.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * Prazo cumprido ou cancelado, ou audiência realizada ou cancelada, não é editado (HU27): reabra
 * antes.
 */
public class CompromissoFinalizadoException extends RegraNegocioException {

	private CompromissoFinalizadoException(String tipo, String mensagem) {
		super(tipo, mensagem);
	}

	static CompromissoFinalizadoException prazo(StatusPrazo status) {
		return new CompromissoFinalizadoException("prazo-finalizado", "O prazo está "
				+ status.name().toLowerCase(java.util.Locale.ROOT) + " e não pode ser editado. Reabra-o antes.");
	}

	static CompromissoFinalizadoException audiencia(StatusAudiencia status) {
		return new CompromissoFinalizadoException("audiencia-finalizada", "A audiência está "
				+ status.name().toLowerCase(java.util.Locale.ROOT) + " e não pode ser editada. Reabra-a antes.");
	}

}
