package br.com.juridora.compartilhado.infraestrutura.armazenamento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ArmazenamentoEmDiscoTest {

	@TempDir
	Path pasta;

	@Test
	void gravaLeERemove() throws IOException {
		ArmazenamentoEmDisco armazenamento = new ArmazenamentoEmDisco(pasta);
		String chave = UUID.randomUUID() + "/" + UUID.randomUUID();
		byte[] conteudo = "conteúdo".getBytes(StandardCharsets.UTF_8);

		armazenamento.gravar(chave, new ByteArrayInputStream(conteudo), conteudo.length, "text/plain");

		try (InputStream lido = armazenamento.abrir(chave)) {
			assertThat(lido.readAllBytes()).isEqualTo(conteudo);
		}
		try (var arquivos = Files.list(pasta.resolve(chave).getParent())) {
			assertThat(arquivos).hasSize(1);
		}
		armazenamento.remover(chave);
		armazenamento.remover(chave);
		assertThat(pasta.resolve(chave)).doesNotExist();
		assertThatThrownBy(() -> armazenamento.abrir(chave)).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void tamanhoDiferenteDoInformadoNaoDeixaArquivo() throws IOException {
		ArmazenamentoEmDisco armazenamento = new ArmazenamentoEmDisco(pasta);
		String chave = UUID.randomUUID() + "/" + UUID.randomUUID();

		assertThatThrownBy(() -> armazenamento.gravar(chave, new ByteArrayInputStream(new byte[3]), 5, "text/plain"))
				.isInstanceOf(IllegalStateException.class);

		try (var arquivos = Files.list(pasta.resolve(chave).getParent())) {
			assertThat(arquivos).isEmpty();
		}
	}

	@Test
	void recusaChaveForaDoPadrao() {
		ArmazenamentoEmDisco armazenamento = new ArmazenamentoEmDisco(pasta);

		for (String chave : new String[] { "../fora", UUID.randomUUID() + "/../../x", "a/b", "/etc/passwd" }) {
			assertThatThrownBy(() -> armazenamento.abrir(chave)).as(chave)
					.isInstanceOf(IllegalArgumentException.class);
		}
	}

}
