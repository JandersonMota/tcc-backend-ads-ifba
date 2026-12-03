package br.com.juridora.compartilhado.infraestrutura.web;

import java.net.URI;
import java.util.List;

import br.com.juridora.compartilhado.excecao.AcessoNegadoException;
import br.com.juridora.compartilhado.excecao.AutenticacaoException;
import br.com.juridora.compartilhado.excecao.ConflitoException;
import br.com.juridora.compartilhado.excecao.ConteudoMuitoGrandeException;
import br.com.juridora.compartilhado.excecao.ConteudoNaoSuportadoException;
import br.com.juridora.compartilhado.excecao.LimiteExcedidoException;
import br.com.juridora.compartilhado.excecao.NegocioException;
import br.com.juridora.compartilhado.excecao.RecursoExpiradoException;
import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.juridora.compartilhado.excecao.RegraNegocioException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduz erros para Problem Details (RFC 9457), conforme a Especificação da API.
 * <ul>
 *   <li>erro de validação do corpo → 400, com a lista {@code campos};</li>
 *   <li>{@link AutenticacaoException} → 401;</li>
 *   <li>{@link AcessoNegadoException} → 403;</li>
 *   <li>{@link RecursoNaoEncontradoException} → 404;</li>
 *   <li>{@link ConflitoException} → 409;</li>
 *   <li>{@link RecursoExpiradoException} → 410;</li>
 *   <li>{@link ConteudoMuitoGrandeException} e upload acima do limite do multipart → 413;</li>
 *   <li>{@link ConteudoNaoSuportadoException} → 415;</li>
 *   <li>{@link RegraNegocioException} → 422;</li>
 *   <li>{@link LimiteExcedidoException} → 429, com {@code Retry-After} em segundos;</li>
 *   <li>demais {@link NegocioException} → 400.</li>
 * </ul>
 * As mensagens não repetem os valores enviados (ex.: senha ou e-mail).
 */
@RestControllerAdvice
class TratadorErros extends ResponseEntityExceptionHandler {

	private static final String PREFIXO_TIPO = "/problemas/";

	/** Campo inválido do corpo da requisição. */
	record CampoInvalido(String campo, String mensagem) {
	}

	@ExceptionHandler(NegocioException.class)
	ResponseEntity<ProblemDetail> tratarNegocio(NegocioException excecao) {
		HttpStatus status = switch (excecao) {
			case AutenticacaoException _ -> HttpStatus.UNAUTHORIZED;
			case AcessoNegadoException _ -> HttpStatus.FORBIDDEN;
			case RecursoNaoEncontradoException _ -> HttpStatus.NOT_FOUND;
			case ConflitoException _ -> HttpStatus.CONFLICT;
			case RecursoExpiradoException _ -> HttpStatus.GONE;
			case ConteudoMuitoGrandeException _ -> HttpStatus.CONTENT_TOO_LARGE;
			case ConteudoNaoSuportadoException _ -> HttpStatus.UNSUPPORTED_MEDIA_TYPE;
			case RegraNegocioException _ -> HttpStatus.UNPROCESSABLE_CONTENT;
			case LimiteExcedidoException _ -> HttpStatus.TOO_MANY_REQUESTS;
			default -> HttpStatus.BAD_REQUEST;
		};
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, excecao.getMessage());
		problema.setType(URI.create(PREFIXO_TIPO + excecao.tipo()));
		problema.setTitle(titulo(status));
		ResponseEntity.BodyBuilder resposta = ResponseEntity.status(status);
		if (excecao instanceof LimiteExcedidoException limite) {
			// Arredonda para cima: Retry-After 0 faria o cliente tentar de novo cedo demais.
			long segundos = Math.max(1, (limite.aguardar().toMillis() + 999) / 1000);
			resposta.header(HttpHeaders.RETRY_AFTER, String.valueOf(segundos));
		}
		return resposta.body(problema);
	}

	private static String titulo(HttpStatus status) {
		return switch (status) {
			case UNAUTHORIZED -> "Não autenticado";
			case FORBIDDEN -> "Sem permissão";
			case NOT_FOUND -> "Não encontrado";
			case CONFLICT -> "Conflito com dado existente";
			case GONE -> "Não está mais disponível";
			case CONTENT_TOO_LARGE -> "Conteúdo grande demais";
			case UNSUPPORTED_MEDIA_TYPE -> "Formato não aceito";
			case UNPROCESSABLE_CONTENT -> "Regra de negócio violada";
			case TOO_MANY_REQUESTS -> "Muitas tentativas";
			default -> "Dados inválidos";
		};
	}

	/**
	 * Upload acima de {@code spring.servlet.multipart.max-file-size} (documentos, HU33): o multipart é
	 * recusado antes do controller, com o mesmo tipo de problema do limite conferido no caso de uso.
	 */
	@Override
	protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException excecao,
			HttpHeaders cabecalhos, HttpStatusCode status, WebRequest requisicao) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONTENT_TOO_LARGE,
				"O arquivo passa do tamanho máximo aceito.");
		problema.setType(URI.create(PREFIXO_TIPO + "arquivo-muito-grande"));
		problema.setTitle(titulo(HttpStatus.CONTENT_TOO_LARGE));
		return handleExceptionInternal(excecao, problema, cabecalhos, HttpStatus.CONTENT_TOO_LARGE, requisicao);
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException excecao,
			HttpHeaders cabecalhos, HttpStatusCode status, WebRequest requisicao) {
		List<CampoInvalido> campos = excecao.getBindingResult().getFieldErrors().stream()
				.map(erro -> new CampoInvalido(erro.getField(), erro.getDefaultMessage()))
				.toList();
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
				"Um ou mais campos estão inválidos.");
		problema.setType(URI.create(PREFIXO_TIPO + "dados-invalidos"));
		problema.setTitle("Dados inválidos");
		problema.setProperty("campos", campos);
		return handleExceptionInternal(excecao, problema, cabecalhos, HttpStatus.BAD_REQUEST, requisicao);
	}

}
