package br.com.juridora.compartilhado.infraestrutura.armazenamento;

import java.io.InputStream;
import java.util.Objects;

import br.com.juridora.compartilhado.armazenamento.ArmazenamentoDeArquivos;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

/**
 * Arquivos (documentos e backups) num bucket S3-compatível (ADR-017): AWS S3, MinIO, Cloudflare R2.
 * O bucket é criado e protegido fora da aplicação (privado, com versionamento e criptografia do
 * lado do servidor); a aplicação só grava, lê e apaga objetos pela chave {@code <tenant>/<uuid>}.
 */
public class ArmazenamentoS3 implements ArmazenamentoDeArquivos, AutoCloseable {

	private final S3Client s3;

	private final String bucket;

	public ArmazenamentoS3(S3Client s3, String bucket) {
		this.s3 = Objects.requireNonNull(s3, "cliente S3 é obrigatório");
		if (bucket == null || bucket.isBlank()) {
			throw new IllegalArgumentException("juridora.armazenamento.s3.bucket é obrigatório");
		}
		this.bucket = bucket;
	}

	@Override
	public void gravar(String chave, InputStream conteudo, long tamanho, String tipoConteudo) {
		s3.putObject(pedido -> pedido.bucket(bucket).key(chave).contentType(tipoConteudo).contentLength(tamanho),
				RequestBody.fromInputStream(conteudo, tamanho));
	}

	@Override
	public InputStream abrir(String chave) {
		try {
			return s3.getObject(pedido -> pedido.bucket(bucket).key(chave));
		}
		catch (NoSuchKeyException excecao) {
			throw new IllegalStateException("Conteúdo do documento ausente no armazenamento", excecao);
		}
	}

	@Override
	public void remover(String chave) {
		// O S3 responde sucesso também para chave que não existe.
		s3.deleteObject(pedido -> pedido.bucket(bucket).key(chave));
	}

	@Override
	public void close() {
		s3.close();
	}

}
