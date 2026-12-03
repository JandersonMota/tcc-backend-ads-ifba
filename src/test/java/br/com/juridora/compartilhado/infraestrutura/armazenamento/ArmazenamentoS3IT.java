package br.com.juridora.compartilhado.infraestrutura.armazenamento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * HU33 – adaptador S3 contra um serviço S3-compatível real em contêiner (Adobe S3Mock), com o
 * cliente configurado como para o MinIO: endpoint próprio e acesso por caminho.
 */
@Testcontainers
class ArmazenamentoS3IT {

	private static final String BUCKET = "documentos";

	@Container
	static final GenericContainer<?> S3 = new GenericContainer<>("adobe/s3mock:5.2.3")
			.withExposedPorts(9090)
			.waitingFor(Wait.forHttp("/").forPort(9090).forStatusCode(200));

	static ArmazenamentoS3 armazenamento;

	@BeforeAll
	static void preparar() {
		S3Client cliente = S3Client.builder()
				.endpointOverride(URI.create("http://" + S3.getHost() + ":" + S3.getMappedPort(9090)))
				.region(Region.SA_EAST_1)
				.forcePathStyle(true)
				.credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("teste", "teste")))
				.build();
		cliente.createBucket(pedido -> pedido.bucket(BUCKET));
		armazenamento = new ArmazenamentoS3(cliente, BUCKET);
	}

	@AfterAll
	static void encerrar() {
		armazenamento.close();
	}

	@Test
	void gravaLeERemove() throws IOException {
		String chave = UUID.randomUUID() + "/" + UUID.randomUUID();
		byte[] conteudo = "%PDF-1.7 conteúdo".getBytes(StandardCharsets.UTF_8);

		armazenamento.gravar(chave, new ByteArrayInputStream(conteudo), conteudo.length, "application/pdf");

		try (InputStream lido = armazenamento.abrir(chave)) {
			assertThat(lido.readAllBytes()).isEqualTo(conteudo);
		}
		armazenamento.remover(chave);
		armazenamento.remover(chave);
		assertThatThrownBy(() -> armazenamento.abrir(chave)).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void exigeBucket() {
		assertThatThrownBy(() -> new ArmazenamentoS3(S3Client.builder().region(Region.SA_EAST_1).build(), " "))
				.isInstanceOf(IllegalArgumentException.class);
	}

}
