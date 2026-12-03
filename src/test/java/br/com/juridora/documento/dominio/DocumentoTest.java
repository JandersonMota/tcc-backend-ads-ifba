package br.com.juridora.documento.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.Test;

class DocumentoTest {

	@Test
	void nomeFicaSoComAUltimaParteDoCaminhoSemControles() {
		assertThat(Documento.nomeLimpo("C:\\fakepath\\Petição.pdf")).isEqualTo("Petição.pdf");
		assertThat(Documento.nomeLimpo("../../etc/passwd.txt")).isEqualTo("passwd.txt");
		assertThat(Documento.nomeLimpo("  contrato\u0000\n.pdf  ")).isEqualTo("contrato.pdf");
		// NFD (macOS) vira NFC: o mesmo nome compara igual.
		assertThat(Documento.nomeLimpo("Petic\u0327a\u0303o.pdf")).isEqualTo("Peti\u00e7\u00e3o.pdf");
	}

	@Test
	void nomeLongoEncurtaMantendoAExtensao() {
		String nome = Documento.nomeLimpo("a".repeat(400) + ".docx");

		assertThat(nome).hasSize(Documento.TAMANHO_NOME).endsWith(".docx");
	}

	@Test
	void nomeVazioNaoEhAceito() {
		for (String nome : new String[] { null, "", "   ", "pasta/", "..", "\u0000" }) {
			assertThatThrownBy(() -> Documento.nomeLimpo(nome)).as(String.valueOf(nome))
					.isInstanceOf(ValidacaoException.class);
		}
	}

	@Test
	void guardaOHashEmHexadecimalEADescricaoLimpa() {
		ArquivoRecebido arquivo = new ArquivoRecebido("a.pdf", TipoDeArquivo.PDF, 10, new byte[] { 0x0A, (byte) 0xFF },
				"chave");

		Documento documento = new Documento(TipoVinculo.CLIENTE, UUID.randomUUID(), arquivo, "  Procuração  ");

		assertThat(documento.getSha256()).isEqualTo("0aff");
		assertThat(documento.getTipoConteudo()).isEqualTo("application/pdf");
		assertThat(documento.getDescricao()).isEqualTo("Procuração");
		assertThat(new Documento(TipoVinculo.CLIENTE, UUID.randomUUID(), arquivo, "  ").getDescricao()).isNull();
		assertThatThrownBy(() -> new Documento(TipoVinculo.CLIENTE, UUID.randomUUID(), arquivo, "x".repeat(501)))
				.isInstanceOf(ValidacaoException.class);
	}

}
