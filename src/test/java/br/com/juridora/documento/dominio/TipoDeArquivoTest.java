package br.com.juridora.documento.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class TipoDeArquivoTest {

	@Test
	void tipoVemDaExtensaoSemDiferenciarMaiusculas() {
		assertThat(TipoDeArquivo.doNome("Petição.PDF")).contains(TipoDeArquivo.PDF);
		assertThat(TipoDeArquivo.doNome("planilha.final.xlsx")).contains(TipoDeArquivo.XLSX);
		assertThat(TipoDeArquivo.doNome("assinatura.p7s")).contains(TipoDeArquivo.P7S);
		assertThat(TipoDeArquivo.doNome("pagina.html")).isEmpty();
		assertThat(TipoDeArquivo.doNome("imagem.svg")).isEmpty();
		assertThat(TipoDeArquivo.doNome("sem-extensao")).isEmpty();
		assertThat(TipoDeArquivo.doNome("termina-em-ponto.")).isEmpty();
	}

	@Test
	void conteudoPrecisaTerAAssinaturaDoFormato() {
		byte[] pdf = "%PDF-1.7".getBytes(StandardCharsets.US_ASCII);
		byte[] zip = { 'P', 'K', 3, 4, 20, 0 };
		byte[] ole = { (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1 };
		byte[] png = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A };
		byte[] webp = "RIFF\0\0\0\0WEBPVP8 ".getBytes(StandardCharsets.ISO_8859_1);
		byte[] heic = "\0\0\0\u0018ftypheic".getBytes(StandardCharsets.ISO_8859_1);
		byte[] executavel = { 'M', 'Z', (byte) 0x90, 0 };

		assertThat(TipoDeArquivo.PDF.confere(pdf)).isTrue();
		assertThat(TipoDeArquivo.PDF.confere(executavel)).isFalse();
		assertThat(TipoDeArquivo.DOCX.confere(zip)).isTrue();
		assertThat(TipoDeArquivo.DOCX.confere(ole)).isFalse();
		assertThat(TipoDeArquivo.DOC.confere(ole)).isTrue();
		assertThat(TipoDeArquivo.PNG.confere(png)).isTrue();
		assertThat(TipoDeArquivo.WEBP.confere(webp)).isTrue();
		assertThat(TipoDeArquivo.HEIC.confere(heic)).isTrue();
		assertThat(TipoDeArquivo.JPG.confere(png)).isFalse();
		assertThat(TipoDeArquivo.PDF.confere(new byte[] { '%', 'P' })).isFalse();
	}

	@Test
	void textoNaoTemByteNulo() {
		assertThat(TipoDeArquivo.CSV.confere("nome;valor\r\nAna;10,00".getBytes(StandardCharsets.UTF_8))).isTrue();
		assertThat(TipoDeArquivo.TXT.confere("ação".getBytes(StandardCharsets.ISO_8859_1))).isTrue();
		assertThat(TipoDeArquivo.TXT.confere(new byte[] { 'M', 'Z', 0, 0 })).isFalse();
		assertThat(TipoDeArquivo.TXT.confere(new byte[0])).isFalse();
	}

}
