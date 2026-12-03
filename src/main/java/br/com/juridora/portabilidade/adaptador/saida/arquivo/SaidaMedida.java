package br.com.juridora.portabilidade.adaptador.saida.arquivo;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Escreve na entrada do ZIP contando os bytes e calculando o SHA-256 (para o manifesto). Fechar só
 * descarrega: quem fecha a entrada e o ZIP é o pacote.
 */
final class SaidaMedida extends FilterOutputStream {

	private final MessageDigest digest;

	private long tamanho;

	SaidaMedida(OutputStream destino) {
		super(destino);
		try {
			this.digest = MessageDigest.getInstance("SHA-256");
		}
		catch (NoSuchAlgorithmException excecao) {
			throw new IllegalStateException(excecao);
		}
	}

	@Override
	public void write(int b) throws IOException {
		out.write(b);
		digest.update((byte) b);
		tamanho++;
	}

	@Override
	public void write(byte[] bytes, int inicio, int quantidade) throws IOException {
		out.write(bytes, inicio, quantidade);
		digest.update(bytes, inicio, quantidade);
		tamanho += quantidade;
	}

	@Override
	public void close() throws IOException {
		flush();
	}

	long tamanho() {
		return tamanho;
	}

	String sha256() {
		return HexFormat.of().formatHex(digest.digest());
	}

}
