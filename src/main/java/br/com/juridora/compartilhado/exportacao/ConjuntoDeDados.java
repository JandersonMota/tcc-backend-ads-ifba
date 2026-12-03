package br.com.juridora.compartilhado.exportacao;

/**
 * Os conjuntos de dados do escritório que o backup leva inteiros e a exportação escolhe (HU35,
 * RN26). A ordem é a do pacote.
 */
public enum ConjuntoDeDados {

	/** O escritório (nome, plano). */
	ESCRITORIO("escritorio"),

	/** Usuários (sem a senha), grupos e permissões. */
	USUARIOS("usuarios"),

	CLIENTES("clientes"),

	/** Processos, envolvidos, partes, movimentações, prazos e audiências. */
	PROCESSOS("processos"),

	/** Atividades, comentários e equipes. */
	ATIVIDADES("atividades"),

	/** Honorários, contratos, contas, pagamentos, receitas, despesas, categorias e centros de custo. */
	FINANCEIRO("financeiro"),

	/** Os metadados e os arquivos dos documentos. */
	DOCUMENTOS("documentos"),

	/** O registro de auditoria. */
	AUDITORIA("auditoria");

	private final String pasta;

	ConjuntoDeDados(String pasta) {
		this.pasta = pasta;
	}

	/** A pasta do conjunto no pacote. */
	public String pasta() {
		return pasta;
	}

}
