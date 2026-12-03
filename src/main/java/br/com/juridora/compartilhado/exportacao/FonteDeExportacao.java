package br.com.juridora.compartilhado.exportacao;

/**
 * As tabelas de um módulo no backup e na exportação dos dados do escritório (HU35). Cada módulo
 * implementa a sua (um bean) e escolhe o que sai: nada de senhas, chaves internas ou dados de
 * outro escritório. Vários módulos podem contribuir para o mesmo conjunto.
 */
public interface FonteDeExportacao {

	ConjuntoDeDados conjunto();

	/**
	 * Escreve as tabelas (e, nos documentos, os arquivos) na saída. Roda no escritório da execução,
	 * dentro da transação de leitura do pacote (o mesmo retrato do banco para todos os módulos).
	 */
	void exportar(SaidaDaExportacao saida);

}
