package br.com.juridora.documento.dominio;

import java.util.Objects;

/**
 * Arquivo enviado, já conferido (nome, tipo e tamanho) e gravado no armazenamento.
 *
 * @param nome    o nome limpo ({@link Documento#nomeLimpo})
 * @param tipo    o tipo pela extensão, com a assinatura conferida
 * @param tamanho em bytes
 * @param sha256  o hash do conteúdo gravado
 * @param chave   onde o conteúdo ficou no armazenamento
 */
public record ArquivoRecebido(String nome, TipoDeArquivo tipo, long tamanho, byte[] sha256, String chave) {

	public ArquivoRecebido {
		Objects.requireNonNull(nome, "nome é obrigatório");
		Objects.requireNonNull(tipo, "tipo é obrigatório");
		if (tamanho <= 0 || tamanho > Documento.TAMANHO_MAXIMO) {
			throw new IllegalArgumentException("tamanho fora do aceito");
		}
	}

}
