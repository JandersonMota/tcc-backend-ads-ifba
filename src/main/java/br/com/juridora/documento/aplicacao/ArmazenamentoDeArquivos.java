package br.com.juridora.documento.aplicacao;

import java.io.InputStream;

/**
 * Porta de saída para o conteúdo dos documentos (HU33, ADR-017): disco local ou serviço
 * S3-compatível, escolhido por configuração ({@code juridora.armazenamento.tipo}). A chave é gerada
 * pela aplicação ({@code <tenant>/<uuid>}), nunca a partir do nome enviado.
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
