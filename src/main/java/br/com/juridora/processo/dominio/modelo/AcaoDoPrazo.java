package br.com.juridora.processo.dominio.modelo;

/**
 * Ações que mudam o status de um prazo (HU27), uma rota cada:
 * <pre>
 * PENDENTE --cumprir--> CUMPRIDO
 * PENDENTE --cancelar--> CANCELADO
 * CUMPRIDO | CANCELADO --reabrir--> PENDENTE
 * </pre>
 * A ação cujo destino já é o status atual não muda nada.
 */
public enum AcaoDoPrazo {

	CUMPRIR(StatusPrazo.CUMPRIDO),
	CANCELAR(StatusPrazo.CANCELADO),
	REABRIR(StatusPrazo.PENDENTE);

	private final StatusPrazo destino;

	AcaoDoPrazo(StatusPrazo destino) {
		this.destino = destino;
	}

	public StatusPrazo destino() {
		return destino;
	}

}
