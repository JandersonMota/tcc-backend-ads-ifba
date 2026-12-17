package br.com.juridora.compartilhado;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

/**
 * A documentação da API (Swagger UI e {@code /v3/api-docs}) expõe todo o contrato: sem perfil,
 * como em produção, fica desligada; só o perfil {@code local} e os testes a ligam.
 */
class DocumentacaoApiForaDeProducaoTest {

	@Test
	void desligadaNaConfiguracaoPrincipalELigadaNoPerfilLocal() {
		Properties principal = yaml("application.yaml");
		Properties local = yaml("application-local.yaml");

		assertThat(principal).containsEntry("springdoc.api-docs.enabled", false)
				.containsEntry("springdoc.swagger-ui.enabled", false);
		assertThat(local).containsEntry("springdoc.api-docs.enabled", true)
				.containsEntry("springdoc.swagger-ui.enabled", true);
	}

	private static Properties yaml(String arquivo) {
		YamlPropertiesFactoryBean fabrica = new YamlPropertiesFactoryBean();
		fabrica.setResources(new ClassPathResource(arquivo));
		return fabrica.getObject();
	}

}
