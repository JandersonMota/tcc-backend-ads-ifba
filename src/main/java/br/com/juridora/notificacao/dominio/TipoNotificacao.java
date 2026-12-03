package br.com.juridora.notificacao.dominio;

/**
 * O que aconteceu (HU34, decisão do autor em 03/12/2026: atividades e agenda). A notificação vai a
 * quem precisa agir, nunca a quem fez a ação.
 */
public enum TipoNotificacao {

	/** A atividade foi delegada ao destinatário (RN17). */
	ATIVIDADE_DELEGADA(EntidadeNotificada.ATIVIDADE),

	/** A atividade entrou na fila de uma equipe do destinatário (HU28): um dos membros a assume. */
	ATIVIDADE_NA_FILA_DA_EQUIPE(EntidadeNotificada.ATIVIDADE),

	/** Alguém comentou numa atividade de que o destinatário é o responsável (HU29). */
	ATIVIDADE_COMENTADA(EntidadeNotificada.ATIVIDADE),

	/** Um prazo do processo passou a ter o destinatário como responsável (HU27). */
	PRAZO_ATRIBUIDO(EntidadeNotificada.PROCESSO),

	/** Uma audiência do processo passou a ter o destinatário como responsável (HU27). */
	AUDIENCIA_ATRIBUIDA(EntidadeNotificada.PROCESSO),

	/** A data e a hora de uma audiência do destinatário mudaram (HU27). */
	AUDIENCIA_REDESIGNADA(EntidadeNotificada.PROCESSO);

	private final EntidadeNotificada entidade;

	TipoNotificacao(EntidadeNotificada entidade) {
		this.entidade = entidade;
	}

	public EntidadeNotificada entidade() {
		return entidade;
	}

}
