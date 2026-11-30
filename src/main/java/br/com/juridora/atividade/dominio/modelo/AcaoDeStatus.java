package br.com.juridora.atividade.dominio.modelo;

/**
 * Ações que mudam o status da atividade (HU20, RF20), com os nomes do diagrama de estados (RN15):
 * <pre>
 * A_FAZER --iniciar--> EM_ANDAMENTO --concluir--> CONCLUIDA --reabrir--> REFAZER --retomar--> EM_ANDAMENTO
 * A_FAZER, EM_ANDAMENTO, REFAZER --bloquear--> BLOQUEADA --desbloquear--> status anterior
 * A_FAZER, EM_ANDAMENTO, REFAZER, BLOQUEADA --cancelar--> CANCELADA (final)
 * </pre>
 */
public enum AcaoDeStatus {

	INICIAR("iniciar"),
	CONCLUIR("concluir"),
	REABRIR("reabrir"),
	RETOMAR("retomar"),
	BLOQUEAR("bloquear"),
	DESBLOQUEAR("desbloquear"),
	CANCELAR("cancelar");

	private final String verbo;

	AcaoDeStatus(String verbo) {
		this.verbo = verbo;
	}

	/** O verbo, como na rota ({@code /api/atividades/{id}/iniciar}). */
	public String verbo() {
		return verbo;
	}

}
