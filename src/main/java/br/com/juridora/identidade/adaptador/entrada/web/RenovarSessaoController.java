package br.com.juridora.identidade.adaptador.entrada.web;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.seguranca.ClaimsToken;
import br.com.juridora.identidade.aplicacao.RenovarSessaoServico;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Renovação da sessão (ADR-018). Rota autenticada: troca o token do cabeçalho
 * {@code Authorization}, ainda válido, por um novo; o antigo passa a responder 401.
 */
@RestController
@RequestMapping("/api/autenticacao")
@Tag(name = "Autenticação", description = "Cadastro de escritório e login (públicos) e logout")
class RenovarSessaoController {

	private final RenovarSessaoServico renovarSessao;

	RenovarSessaoController(RenovarSessaoServico renovarSessao) {
		this.renovarSessao = renovarSessao;
	}

	@PostMapping("/renovar")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Renova a sessão", description = """
			Troca o token da requisição, ainda válido, por um novo com as permissões atuais; o \
			antigo é revogado. A sessão dura no máximo `juridora.seguranca.jwt.duracao-maxima-sessao` \
			(12 h) desde o login: o último token expira nesse limite (`expiraEm` menor) e depois \
			disso a renovação responde 401 `sessao-expirada`.""")
	LoginResponse renovar(@AuthenticationPrincipal Jwt token) {
		// O filtro de segurança já recusou tokens sem jti, iat ou exp válidos.
		return LoginResponse.de(renovarSessao.renovar(UUID.fromString(token.getId()), token.getExpiresAt(),
				inicioDaSessao(token)));
	}

	/** {@code auth_time}; tokens emitidos antes dele existir contam a sessão do {@code iat}. */
	private static Instant inicioDaSessao(Jwt token) {
		return token.getClaims().get(ClaimsToken.INICIO_SESSAO) instanceof Number segundos
				? Instant.ofEpochSecond(segundos.longValue())
				: token.getIssuedAt();
	}

}
