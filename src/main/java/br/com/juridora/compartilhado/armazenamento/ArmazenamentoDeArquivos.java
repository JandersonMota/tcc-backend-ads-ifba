package br.com.juridora.compartilhado.armazenamento;

import java.io.InputStream;

/**
 * Porta de saída para conteúdo binário (ADR-017): documentos (HU33) e arquivos de backup e
 * exportação (HU35), em disco local ou serviço S3-compatível, escolhido por configuração
 * ({@code juridora.armazenamento.tipo}). A chave é gerada pela aplicação ({@code <tenant>/<uuid>}),
 * nunca a partir do nome enviado.
 */
public interface ArmazenamentoDeArquivos {

	/**
	 * Grava o conteúdo na chave.
	 *
	 * @param tamanho      quantos bytes o conteúdo tem
	 * @param tipoConteudo o tipo de conteúdo gravado com o arquivo
	 */
	void gravar(String chave, InputStream conteudo, long tamanho, String tipoConteudo);

	/** Abre o conteúdo para leitura; quem chama fecha o fluxo. */
	InputStream abrir(String chave);

	/** Apaga o conteúdo; chave que não existe não é erro. */
	void remover(String chave);

}
