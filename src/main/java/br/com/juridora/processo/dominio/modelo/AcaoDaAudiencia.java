package br.com.juridora.processo.dominio.modelo;

/**
 * Ações que mudam o status de uma audiência (HU27), uma rota cada:
 * <pre>
 * AGENDADA --realizar--> REALIZADA (só depois da data e hora)
 * AGENDADA --cancelar--> CANCELADA
 * REALIZADA | CANCELADA --reabrir--> AGENDADA
 * </pre>
 * A ação cujo destino já é o status atual não muda nada.
 */
public enum AcaoDaAudiencia {

	REALIZAR(StatusAudiencia.REALIZADA),
	CANCELAR(StatusAudiencia.CANCELADA),
	REABRIR(StatusAudiencia.AGENDADA);

	private final StatusAudiencia destino;

	AcaoDaAudiencia(StatusAudiencia destino) {
		this.destino = destino;
	}

	public StatusAudiencia destino() {
		return destino;
	}

}
