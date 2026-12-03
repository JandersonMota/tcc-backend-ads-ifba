package br.com.juridora.compartilhado.infraestrutura.armazenamento;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.regex.Pattern;

import br.com.juridora.compartilhado.armazenamento.ArmazenamentoDeArquivos;

/**
 * Arquivos (documentos e backups) numa pasta local (ADR-017): desenvolvimento, testes e instalação
 * com uma instância só (a pasta deve ser um volume persistente com backup). Grava num arquivo
 * temporário da mesma pasta e só então o move para a chave, de uma vez: quem lê nunca vê um
 * arquivo pela metade.
 */
public class ArmazenamentoEmDisco implements ArmazenamentoDeArquivos {

	/** {@code <tenant>/<uuid>}: nada de {@code ..}, barras extras ou nomes enviados pelo usuário. */
	private static final Pattern CHAVE = Pattern.compile("[0-9a-f-]{36}/[0-9a-f-]{36}");

	private final Path raiz;

	public ArmazenamentoEmDisco(Path raiz) {
		this.raiz = raiz.toAbsolutePath().normalize();
		try {
			Files.createDirectories(this.raiz);
		}
		catch (IOException excecao) {
			throw new UncheckedIOException("Pasta do armazenamento indisponível: " + this.raiz, excecao);
		}
	}

	@Override
	public void gravar(String chave, InputStream conteudo, long tamanho, String tipoConteudo) {
		Path destino = caminho(chave);
		Path temporario = null;
		try {
			Files.createDirectories(destino.getParent());
			temporario = Files.createTempFile(destino.getParent(), ".", ".parcial");
			long gravados = Files.copy(conteudo, temporario, StandardCopyOption.REPLACE_EXISTING);
			if (gravados != tamanho) {
				throw new IllegalStateException("Conteúdo com tamanho diferente do informado");
			}
			Files.move(temporario, destino, StandardCopyOption.ATOMIC_MOVE);
		}
		catch (IOException excecao) {
			throw new UncheckedIOException(excecao);
		}
		finally {
			apagarSemFalhar(temporario);
		}
	}

	@Override
	public InputStream abrir(String chave) {
		try {
			return Files.newInputStream(caminho(chave));
		}
		catch (NoSuchFileException excecao) {
			throw new IllegalStateException("Conteúdo do documento ausente no armazenamento", excecao);
		}
		catch (IOException excecao) {
			throw new UncheckedIOException(excecao);
		}
	}

	@Override
	public void remover(String chave) {
		try {
			Files.deleteIfExists(caminho(chave));
		}
		catch (IOException excecao) {
			throw new UncheckedIOException(excecao);
		}
	}

	private Path caminho(String chave) {
		if (chave == null || !CHAVE.matcher(chave).matches()) {
			throw new IllegalArgumentException("Chave de armazenamento inválida");
		}
		Path caminho = raiz.resolve(chave).normalize();
		if (!caminho.startsWith(raiz)) {
			throw new IllegalArgumentException("Chave de armazenamento inválida");
		}
		return caminho;
	}

	private static void apagarSemFalhar(Path temporario) {
		if (temporario == null) {
			return;
		}
		try {
			Files.deleteIfExists(temporario);
		}
		catch (IOException excecao) {
			// Sobra um .parcial na pasta, sem metadados: ninguém o lê.
		}
	}

}
