package br.com.juridora.arquitetura;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import io.swagger.v3.oas.annotations.media.Schema;
import org.junit.jupiter.api.Test;

/**
 * O SpringDoc nomeia o esquema OpenAPI de um record pelo nome simples da classe: dois records
 * da camada web com o mesmo nome (como os {@code Item} aninhados de dois relatórios) viram um
 * esquema só, e o cliente TypeScript do frontend recebe o formato errado para um deles. Records
 * com o mesmo nome declaram {@code @Schema(name = ...)} distintos.
 */
class NomesDosEsquemasTest {

	private static final JavaClasses CLASSES = new ClassFileImporter()
			.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
			.importPackages("br.com.juridora");

	@Test
	void recordsDaCamadaWebTemNomesDeEsquemaUnicos() {
		Map<String, List<String>> porNome = CLASSES.stream()
				.filter(classe -> classe.getPackageName().contains(".adaptador.entrada.web"))
				.filter(classe -> classe.reflect().isRecord())
				.collect(Collectors.groupingBy(NomesDosEsquemasTest::nomeDoEsquema,
						Collectors.mapping(JavaClass::getName, Collectors.toList())));

		assertThat(porNome).isNotEmpty();
		assertThat(porNome.entrySet()).filteredOn(nome -> nome.getValue().size() > 1)
			.as("records com o mesmo nome de esquema OpenAPI").isEmpty();
	}

	private static String nomeDoEsquema(JavaClass classe) {
		return classe.tryGetAnnotationOfType(Schema.class)
				.map(Schema::name)
				.filter(nome -> !nome.isBlank())
				.orElse(classe.getSimpleName());
	}

}
