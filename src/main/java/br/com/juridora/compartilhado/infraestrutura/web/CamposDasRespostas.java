package br.com.juridora.compartilhado.infraestrutura.web;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.converter.ModelConverterContext;
import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.Schema;
import org.jspecify.annotations.Nullable;
import org.springframework.data.web.PagedModel;

/**
 * Obrigatoriedade dos campos das respostas na especificação OpenAPI, para o cliente TypeScript
 * do frontend não ver todo campo como opcional. Os records de resposta (todo record que não é
 * {@code *Request}) sempre trazem todos os campos no JSON, porque o Jackson grava os nulos:
 * todos são {@code required}, e os que podem vir {@code null} levam {@link Nullable} (JSpecify)
 * no componente e ganham o tipo {@code null} ({@code string | null} no TypeScript). Nos
 * {@code *Request}, quem decide é a Bean Validation ({@code @NotNull}, {@code @NotBlank}...),
 * como o SpringDoc já faz.
 */
class CamposDasRespostas implements ModelConverter {

	private static final String SUFIXO_REQUISICAO = "Request";

	private static final String PREFIXO_REFERENCIA = "#/components/schemas/";

	@Override
	public @Nullable Schema resolve(AnnotatedType tipo, ModelConverterContext contexto, Iterator<ModelConverter> cadeia) {
		Schema esquema = cadeia.hasNext() ? cadeia.next().resolve(tipo, contexto, cadeia) : null;
		if (esquema == null || tipo.getType() == null) {
			return esquema;
		}
		Class<?> classe = classe(tipo.getType());
		if (classe == null) {
			return esquema;
		}
		boolean resposta = classe.isRecord() && !classe.getSimpleName().endsWith(SUFIXO_REQUISICAO);
		boolean pagina = PagedModel.class.isAssignableFrom(classe);
		if (!resposta && !pagina) {
			return esquema;
		}
		Schema modelo = modelo(esquema, contexto);
		if (modelo == null || modelo.getProperties() == null) {
			return esquema;
		}
		if (pagina) {
			obrigatorios(modelo, List.of("content", "page"));
			return esquema;
		}
		for (RecordComponent componente : classe.getRecordComponents()) {
			String nome = componente.getName();
			Schema propriedade = (Schema) modelo.getProperties().get(nome);
			if (propriedade == null) {
				continue;
			}
			if (componente.getAnnotatedType().isAnnotationPresent(Nullable.class)) {
				modelo.getProperties().put(nome, anulavel(propriedade));
			}
			obrigatorios(modelo, List.of(nome));
		}
		return esquema;
	}

	/**
	 * Classe do tipo pedido. O swagger-core passa {@code Class}, tipo parametrizado ou o
	 * {@code JavaType} do Jackson 2 dele, que não está no classpath de compilação (a aplicação usa
	 * o Jackson 3): este é lido pelo {@code getRawClass()}.
	 */
	private static @Nullable Class<?> classe(Type tipo) {
		return switch (tipo) {
			case Class<?> classe -> classe;
			case ParameterizedType parametrizado when parametrizado.getRawType() instanceof Class<?> classe -> classe;
			default -> {
				try {
					yield tipo.getClass().getMethod("getRawClass").invoke(tipo) instanceof Class<?> classe ? classe : null;
				}
				catch (ReflectiveOperationException naoEhJavaType) {
					yield null;
				}
			}
		};
	}

	/** O esquema devolvido pode ser só a referência ao modelo já definido no contexto. */
	private static @Nullable Schema modelo(Schema esquema, ModelConverterContext contexto) {
		String referencia = esquema.get$ref();
		if (referencia == null) {
			return esquema;
		}
		Map<String, Schema> definidos = contexto.getDefinedModels();
		return definidos.get(referencia.substring(referencia.lastIndexOf('/') + 1));
	}

	private static void obrigatorios(Schema modelo, List<String> nomes) {
		nomes.stream()
				.filter(nome -> modelo.getProperties().containsKey(nome))
				.filter(nome -> modelo.getRequired() == null || !modelo.getRequired().contains(nome))
				.forEach(modelo::addRequiredItem);
	}

	/**
	 * Tipo simples ganha {@code null} na lista de tipos (OpenAPI 3.1); referência a outro modelo
	 * vira {@code anyOf} com {@code null}, já que {@code $ref} não aceita tipo ao lado.
	 */
	private static Schema anulavel(Schema propriedade) {
		if (propriedade.get$ref() != null) {
			String referencia = propriedade.get$ref().startsWith("#") ? propriedade.get$ref()
					: PREFIXO_REFERENCIA + propriedade.get$ref();
			JsonSchema anulavel = new JsonSchema();
			anulavel.setDescription(propriedade.getDescription());
			anulavel.anyOf(List.of(new JsonSchema().$ref(referencia), new JsonSchema().typesItem("null")));
			return anulavel;
		}
		if (propriedade.getTypes() != null && !propriedade.getTypes().contains("null")) {
			propriedade.addType("null");
		}
		return propriedade;
	}

}
