package br.com.juridora.compartilhado.infraestrutura.armazenamento;

import java.util.Objects;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Onde ficam os arquivos (documentos e backups, ADR-017), em {@code juridora.armazenamento}.
 *
 * @param tipo  {@code DISCO} (padrão) ou {@code S3}
 * @param disco a pasta, para {@code DISCO}
 * @param s3    o bucket e o acesso, para {@code S3}
 */
@ConfigurationProperties("juridora.armazenamento")
record PropriedadesArmazenamento(Tipo tipo, Disco disco, S3 s3) {

	PropriedadesArmazenamento {
		Objects.requireNonNull(tipo, "juridora.armazenamento.tipo é obrigatório");
	}

	enum Tipo {
		DISCO, S3
	}

	/** @param diretorio pasta raiz dos arquivos; criada se não existir */
	record Disco(String diretorio) {
	}

	/**
	 * @param bucket          o bucket, já criado e privado
	 * @param regiao          a região (ex.: {@code sa-east-1}); no MinIO, qualquer uma
	 * @param endpoint        vazio na AWS; o endereço do MinIO ou do R2 nos demais
	 * @param acessoPorCaminho {@code true} no MinIO ({@code http://host/bucket/chave})
	 * @param chaveAcesso     vazia: credenciais do ambiente (variáveis da AWS, perfil, papel da instância)
	 * @param chaveSecreta    par da chave de acesso
	 */
	record S3(String bucket, String regiao, String endpoint, boolean acessoPorCaminho, String chaveAcesso,
			String chaveSecreta) {
	}

}
