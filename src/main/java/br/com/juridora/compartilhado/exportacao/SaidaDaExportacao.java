package br.com.juridora.compartilhado.exportacao;

import java.io.InputStream;
import java.util.List;
import java.util.function.Supplier;

/**
 * Onde as {@link FonteDeExportacao fontes} escrevem (HU35): tabelas, linha a linha, e arquivos.
 * Valores aceitos nas linhas: {@code null}, {@link String}, {@link Boolean}, números (inclusive
 * {@link java.math.BigDecimal}), {@link java.util.UUID}, {@link java.time.LocalDate},
 * {@link java.time.Instant}, {@link List} desses e {@link ValorJson}.
 */
public interface SaidaDaExportacao {

	/**
	 * Abre uma tabela do conjunto; feche depois da última linha.
	 *
	 * @param nome    o nome do arquivo da tabela, sem extensão (ex.: {@code cliente})
	 * @param colunas os nomes das colunas, na ordem dos valores de cada linha
	 */
	Tabela tabela(ConjuntoDeDados conjunto, String nome, List<String> colunas);

	/**
	 * Copia um arquivo binário para o pacote (o conteúdo de um documento).
	 *
	 * @param caminho  dentro da pasta do conjunto (ex.: {@code arquivos/<id>-contrato.pdf})
	 * @param conteudo aberto só na hora da cópia e fechado pela saída
	 */
	void arquivo(ConjuntoDeDados conjunto, String caminho, Supplier<InputStream> conteudo);

	/** Uma tabela aberta. */
	interface Tabela extends AutoCloseable {

		/** Uma linha, com um valor por coluna, na ordem das colunas. */
		void linha(List<?> valores);

		@Override
		void close();

	}

}
