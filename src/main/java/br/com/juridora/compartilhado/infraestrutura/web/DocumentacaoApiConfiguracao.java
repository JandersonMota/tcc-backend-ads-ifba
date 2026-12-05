package br.com.juridora.compartilhado.infraestrutura.web;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.APPLICATION_OCTET_STREAM_VALUE;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI com autenticação Bearer (ADR-011): no Swagger UI, "Authorize" recebe o token
 * do {@code POST /api/autenticacao/login}. Cadastro e login marcam
 * {@code @SecurityRequirements} vazio para aparecerem como públicos.
 * <p>
 * Nas listagens paginadas ({@code @ParameterObject Pageable}), o parâmetro {@code size} vem
 * preenchido com {@value #TAMANHO_DE_PAGINA_NO_EXEMPLO} no Swagger UI.
 * <p>
 * O {@code operationId} (nome dos métodos no cliente TypeScript do frontend) é o nome do
 * método do controller; quando o mesmo nome aparece em mais de um controller, ganha o
 * recurso (nome do controller sem {@code Controller}): {@code buscarProcesso},
 * {@code listarDocumentosDoCliente}. Sem isso, o SpringDoc numeraria ({@code buscar_1}).
 * Um {@code @Operation(operationId = ...)} explícito prevalece.
 * <p>
 * Sem {@code produces} nos controllers, o SpringDoc documenta as respostas como {@code *}{@code /*};
 * o cliente gerado as leria como {@code Blob}. Aqui elas viram {@code application/json}, e as
 * binárias (downloads), {@code application/octet-stream}. Endpoints de criação declaram
 * {@code @ResponseStatus(CREATED)} (e os assíncronos, {@code ACCEPTED}), o mesmo status que o
 * {@code ResponseEntity} devolve, para a especificação mostrar 201/202 em vez de 200. Os campos
 * das respostas são obrigatórios, e os anuláveis marcados com {@code @Nullable} ({@link CamposDasRespostas}).
 */
@Configuration(proxyBeanMethods = false)
class DocumentacaoApiConfiguracao {

	static final String ESQUEMA_BEARER = "bearer";

	static final int TAMANHO_DE_PAGINA_NO_EXEMPLO = 10;

	/** Extensão provisória com o recurso da operação; sai da especificação publicada. */
	private static final String EXTENSAO_RECURSO = "x-recurso";

	private static final String SUFIXO_CONTROLLER = "Controller";

	private static final String QUALQUER_TIPO = "*/*";

	@Bean
	OpenAPI documentacaoApi() {
		return new OpenAPI()
				.info(new Info().title("Juridora API").version("v1"))
				.components(new Components().addSecuritySchemes(ESQUEMA_BEARER, new SecurityScheme()
						.type(SecurityScheme.Type.HTTP)
						.scheme("bearer")
						.bearerFormat("JWT")))
				.addSecurityItem(new SecurityRequirement().addList(ESQUEMA_BEARER));
	}

	@Bean
	CamposDasRespostas camposDasRespostas() {
		return new CamposDasRespostas();
	}

	/** Exemplo do {@code size} em toda listagem paginada, num lugar só. */
	@Bean
	OpenApiCustomizer exemploDoTamanhoDePagina() {
		return openApi -> {
			if (openApi.getPaths() == null) {
				return;
			}
			openApi.getPaths().values().forEach(caminho -> caminho.readOperations().forEach(operacao -> {
				if (operacao.getParameters() != null) {
					operacao.getParameters().stream()
							.filter(parametro -> "query".equals(parametro.getIn()) && "size".equals(parametro.getName()))
							.forEach(parametro -> parametro.setExample(TAMANHO_DE_PAGINA_NO_EXEMPLO));
				}
			}));
		};
	}

	/** Troca o {@code *}{@code /*} das respostas pelo tipo real: JSON ou binário. */
	@Bean
	OpenApiCustomizer tiposDasRespostas() {
		return openApi -> {
			if (openApi.getPaths() == null) {
				return;
			}
			openApi.getPaths().values().stream()
					.flatMap(caminho -> caminho.readOperations().stream())
					.filter(operacao -> operacao.getResponses() != null)
					.flatMap(operacao -> operacao.getResponses().values().stream())
					.map(ApiResponse::getContent)
					.filter(conteudo -> conteudo != null && conteudo.containsKey(QUALQUER_TIPO))
					.forEach(conteudo -> {
						MediaType tipo = conteudo.remove(QUALQUER_TIPO);
						boolean binario = tipo.getSchema() != null && "binary".equals(tipo.getSchema().getFormat());
						conteudo.addMediaType(binario ? APPLICATION_OCTET_STREAM_VALUE : APPLICATION_JSON_VALUE, tipo);
					});
		};
	}

	/** Guarda o nome do método e o recurso; o {@link #operationIdsUnicos()} decide o nome final. */
	@Bean
	OperationCustomizer operationIdPeloMetodo() {
		return (operacao, metodo) -> {
			Operation anotacao = metodo.getMethodAnnotation(Operation.class);
			if (anotacao != null && !anotacao.operationId().isBlank()) {
				return operacao;
			}
			String controller = metodo.getBeanType().getSimpleName();
			String recurso = controller.endsWith(SUFIXO_CONTROLLER)
					? controller.substring(0, controller.length() - SUFIXO_CONTROLLER.length())
					: controller;
			operacao.setOperationId(metodo.getMethod().getName());
			operacao.addExtension(EXTENSAO_RECURSO, recurso);
			return operacao;
		};
	}

	/** Acrescenta o recurso aos nomes repetidos entre controllers. */
	@Bean
	OpenApiCustomizer operationIdsUnicos() {
		return openApi -> {
			if (openApi.getPaths() == null) {
				return;
			}
			List<io.swagger.v3.oas.models.Operation> operacoes = openApi.getPaths().values().stream()
					.flatMap(caminho -> caminho.readOperations().stream())
					.toList();
			Map<String, Long> usos = operacoes.stream()
					.collect(Collectors.groupingBy(io.swagger.v3.oas.models.Operation::getOperationId,
							Collectors.counting()));
			operacoes.forEach(operacao -> {
				if (operacao.getExtensions() == null
						|| !(operacao.getExtensions().remove(EXTENSAO_RECURSO) instanceof String recurso)) {
					return;
				}
				if (operacao.getExtensions().isEmpty()) {
					operacao.setExtensions(null);
				}
				if (usos.get(operacao.getOperationId()) > 1) {
					operacao.setOperationId(operacao.getOperationId() + recurso);
				}
			});
		};
	}

}
