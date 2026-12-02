package br.com.juridora.auditoria.dominio;

/**
 * O que aconteceu (coluna {@code acao}, RN24), sempre ligado a uma {@link EntidadeAuditada}.
 * Um valor por fato de negócio, para o proprietário ler o histórico sem interpretar os dados.
 */
public enum AcaoAuditoria {

	ESCRITORIO_CADASTRADO(EntidadeAuditada.ESCRITORIO),

	USUARIO_CADASTRADO(EntidadeAuditada.USUARIO),
	USUARIO_ALTERADO(EntidadeAuditada.USUARIO),
	USUARIO_GRUPO_ALTERADO(EntidadeAuditada.USUARIO),
	USUARIO_PERMISSOES_ALTERADAS(EntidadeAuditada.USUARIO),
	USUARIO_DESATIVADO(EntidadeAuditada.USUARIO),
	USUARIO_REATIVADO(EntidadeAuditada.USUARIO),

	GRUPO_CRIADO(EntidadeAuditada.GRUPO),
	GRUPO_RENOMEADO(EntidadeAuditada.GRUPO),
	GRUPO_PERMISSOES_ALTERADAS(EntidadeAuditada.GRUPO),
	GRUPO_EXCLUIDO(EntidadeAuditada.GRUPO),

	CLIENTE_CADASTRADO(EntidadeAuditada.CLIENTE),
	CLIENTE_ALTERADO(EntidadeAuditada.CLIENTE),
	CLIENTE_DESATIVADO(EntidadeAuditada.CLIENTE),
	CLIENTE_REATIVADO(EntidadeAuditada.CLIENTE),
	CLIENTE_EXCLUIDO(EntidadeAuditada.CLIENTE),
	PROCESSO_CADASTRADO(EntidadeAuditada.PROCESSO),
	PROCESSO_ALTERADO(EntidadeAuditada.PROCESSO),
	PROCESSO_STATUS_ALTERADO(EntidadeAuditada.PROCESSO),
	PROCESSO_EXCLUIDO(EntidadeAuditada.PROCESSO),
	PROCESSO_CLIENTES_ALTERADOS(EntidadeAuditada.PROCESSO),
	PROCESSO_ADVOGADOS_ALTERADOS(EntidadeAuditada.PROCESSO),
	PROCESSO_PARTE_ADICIONADA(EntidadeAuditada.PROCESSO),
	PROCESSO_PARTE_ALTERADA(EntidadeAuditada.PROCESSO),
	PROCESSO_PARTE_REMOVIDA(EntidadeAuditada.PROCESSO),
	// Sem o prefixo PROCESSO_: a coluna acao tem 30 caracteres.
	MOVIMENTACAO_REGISTRADA(EntidadeAuditada.PROCESSO),
	MOVIMENTACAO_ALTERADA(EntidadeAuditada.PROCESSO),
	MOVIMENTACAO_REMOVIDA(EntidadeAuditada.PROCESSO),
	PRAZO_REGISTRADO(EntidadeAuditada.PROCESSO),
	PRAZO_ALTERADO(EntidadeAuditada.PROCESSO),
	PRAZO_STATUS_ALTERADO(EntidadeAuditada.PROCESSO),
	PRAZO_REMOVIDO(EntidadeAuditada.PROCESSO),
	AUDIENCIA_AGENDADA(EntidadeAuditada.PROCESSO),
	AUDIENCIA_ALTERADA(EntidadeAuditada.PROCESSO),
	AUDIENCIA_STATUS_ALTERADO(EntidadeAuditada.PROCESSO),
	AUDIENCIA_REMOVIDA(EntidadeAuditada.PROCESSO),

	ATIVIDADE_CRIADA(EntidadeAuditada.ATIVIDADE),
	ATIVIDADE_ALTERADA(EntidadeAuditada.ATIVIDADE),
	ATIVIDADE_EXCLUIDA(EntidadeAuditada.ATIVIDADE),
	ATIVIDADE_DELEGADA(EntidadeAuditada.ATIVIDADE),
	ATIVIDADE_STATUS_ALTERADO(EntidadeAuditada.ATIVIDADE),
	ATIVIDADE_ASSUMIDA(EntidadeAuditada.ATIVIDADE),
	ATIVIDADE_COMENTADA(EntidadeAuditada.ATIVIDADE),

	EQUIPE_CRIADA(EntidadeAuditada.EQUIPE),
	EQUIPE_ALTERADA(EntidadeAuditada.EQUIPE),
	EQUIPE_MEMBROS_ALTERADOS(EntidadeAuditada.EQUIPE),
	EQUIPE_EXCLUIDA(EntidadeAuditada.EQUIPE),

	HONORARIO_REGISTRADO(EntidadeAuditada.HONORARIO),
	HONORARIO_ALTERADO(EntidadeAuditada.HONORARIO),
	HONORARIO_EXCLUIDO(EntidadeAuditada.HONORARIO),

	CONTA_RECEBER_REGISTRADA(EntidadeAuditada.CONTA_RECEBER),
	CONTA_RECEBER_ALTERADA(EntidadeAuditada.CONTA_RECEBER),
	CONTA_RECEBER_CANCELADA(EntidadeAuditada.CONTA_RECEBER),
	CONTA_RECEBER_EXCLUIDA(EntidadeAuditada.CONTA_RECEBER),

	CONTA_PAGAR_REGISTRADA(EntidadeAuditada.CONTA_PAGAR),
	CONTA_PAGAR_ALTERADA(EntidadeAuditada.CONTA_PAGAR),
	CONTA_PAGAR_CANCELADA(EntidadeAuditada.CONTA_PAGAR),
	CONTA_PAGAR_EXCLUIDA(EntidadeAuditada.CONTA_PAGAR),

	RECEBIMENTO_REGISTRADO(EntidadeAuditada.CONTA_RECEBER),
	RECEBIMENTO_ESTORNADO(EntidadeAuditada.CONTA_RECEBER),
	PAGAMENTO_REGISTRADO(EntidadeAuditada.CONTA_PAGAR),
	PAGAMENTO_ESTORNADO(EntidadeAuditada.CONTA_PAGAR),

	RECEITA_REGISTRADA(EntidadeAuditada.RECEITA),
	RECEITA_ALTERADA(EntidadeAuditada.RECEITA),
	RECEITA_EXCLUIDA(EntidadeAuditada.RECEITA),

	DESPESA_REGISTRADA(EntidadeAuditada.DESPESA),
	DESPESA_ALTERADA(EntidadeAuditada.DESPESA),
	DESPESA_EXCLUIDA(EntidadeAuditada.DESPESA);

	private final EntidadeAuditada entidade;

	AcaoAuditoria(EntidadeAuditada entidade) {
		this.entidade = entidade;
	}

	public EntidadeAuditada entidade() {
		return entidade;
	}

}
