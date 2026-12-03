package br.com.juridora.documento.configuracao;

import java.net.URI;
import java.nio.file.Path;

import br.com.juridora.documento.adaptador.saida.armazenamento.ArmazenamentoEmDisco;
import br.com.juridora.documento.adaptador.saida.armazenamento.ArmazenamentoS3;
import br.com.juridora.documento.aplicacao.ArmazenamentoDeArquivos;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;

/** Escolhe o armazenamento dos documentos pela configuração (HU33, ADR-017). */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PropriedadesArmazenamento.class)
class ArmazenamentoConfiguracao {

	@Bean
	ArmazenamentoDeArquivos armazenamentoDeArquivos(PropriedadesArmazenamento propriedades) {
		return switch (propriedades.tipo()) {
			case DISCO -> new ArmazenamentoEmDisco(Path.of(propriedades.disco().diretorio()));
			case S3 -> new ArmazenamentoS3(clienteS3(propriedades.s3()), propriedades.s3().bucket());
		};
	}

	private static S3Client clienteS3(PropriedadesArmazenamento.S3 s3) {
		S3ClientBuilder construtor = S3Client.builder()
				.region(Region.of(s3.regiao()))
				.forcePathStyle(s3.acessoPorCaminho());
		if (StringUtils.hasText(s3.endpoint())) {
			construtor.endpointOverride(URI.create(s3.endpoint()));
		}
		if (StringUtils.hasText(s3.chaveAcesso())) {
			construtor.credentialsProvider(
					StaticCredentialsProvider.create(AwsBasicCredentials.create(s3.chaveAcesso(), s3.chaveSecreta())));
		}
		else {
			construtor.credentialsProvider(DefaultCredentialsProvider.builder().build());
		}
		return construtor.build();
	}

}
