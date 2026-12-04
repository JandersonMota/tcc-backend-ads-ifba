package br.com.juridora.notificacao.adaptador.entrada.web;

import java.util.UUID;

import br.com.juridora.notificacao.aplicacao.CentralDeNotificacoesServico;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Central de notificações do usuário do token (HU34, RF37). Sem permissão própria, como o perfil:
 * cada um vê e mexe só nas suas; a de outro usuário ou de outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/notificacoes")
@Tag(name = "Notificações", description = "Central de notificações do usuário")
class NotificacaoController {

	private final CentralDeNotificacoesServico central;

	NotificacaoController(CentralDeNotificacoesServico central) {
		this.central = central;
	}

	@GetMapping
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Lista as minhas notificações",
			description = "Da mais recente para a mais antiga; sort é ignorado. lida=false só as não lidas.")
	PagedModel<NotificacaoResponse> listar(@RequestParam(required = false) Boolean lida,
			@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		return new PagedModel<>(central.listar(lida, pagina).map(NotificacaoResponse::de));
	}

	@GetMapping("/contagem")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Quantas notificações não lidas eu tenho")
	ContagemResponse contarNaoLidas() {
		return new ContagemResponse(central.contarNaoLidas());
	}

	@GetMapping("/{id}")
	@PreAuthorize("isAuthenticated()")
	NotificacaoResponse buscar(@PathVariable UUID id) {
		return NotificacaoResponse.de(central.buscar(id));
	}

	@PostMapping("/{id}/marcar-como-lida")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Marca a notificação como lida", description = "Já lida mantém a data da primeira leitura.")
	NotificacaoResponse marcarComoLida(@PathVariable UUID id) {
		return NotificacaoResponse.de(central.marcarComoLida(id));
	}

	@PostMapping("/marcar-todas-como-lidas")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Marca todas as minhas notificações como lidas")
	MarcadasResponse marcarTodasComoLidas() {
		return new MarcadasResponse(central.marcarTodasComoLidas());
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("isAuthenticated()")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void excluir(@PathVariable UUID id) {
		central.excluir(id);
	}

	/** @param naoLidas quantas notificações do usuário ainda não foram lidas */
	record ContagemResponse(long naoLidas) {
	}

	/** @param marcadas quantas estavam não lidas */
	record MarcadasResponse(int marcadas) {
	}

}
