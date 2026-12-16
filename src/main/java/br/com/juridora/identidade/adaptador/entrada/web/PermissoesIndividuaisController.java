package br.com.juridora.identidade.adaptador.entrada.web;

import java.util.List;
import java.util.UUID;

import br.com.juridora.autorizacao.PermissoesDoUsuario;
import br.com.juridora.identidade.aplicacao.PermissoesIndividuaisServico;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Permissões individuais do usuário (HU30, RF07, RN06): exceções concedidas ou revogadas em
 * relação ao grupo. Exige {@code USUARIO_PERMISSOES_CONFIGURAR}; quem não é o proprietário só
 * concede ou revoga o que tem e não altera as próprias. Usuário de outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/usuarios/{id}/permissoes")
@Tag(name = "Usuários", description = "Equipe do escritório: cadastro, edição, desativação e reativação")
class PermissoesIndividuaisController {

	private final PermissoesIndividuaisServico servico;

	PermissoesIndividuaisController(PermissoesIndividuaisServico servico) {
		this.servico = servico;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('USUARIO_PERMISSOES_CONFIGURAR')")
	@Operation(summary = "Permissões do usuário",
			description = "As do grupo, as concedidas e as revogadas individualmente e as efetivas "
					+ "(grupo + concedidas − revogadas), na ordem do catálogo.")
	PermissoesDoUsuarioResponse consultar(@PathVariable UUID id) {
		return PermissoesDoUsuarioResponse.de(servico.consultar(id));
	}

	@PutMapping
	@PreAuthorize("hasAuthority('USUARIO_PERMISSOES_CONFIGURAR')")
	@Operation(summary = "Substitui as permissões individuais do usuário",
			description = "Conjuntos inteiros; [] limpa. Concedida que o grupo já dá ou revogada que ele não dá "
					+ "é aceita e guardada (vale se o grupo mudar). A mesma permissão nas duas listas → 400. O "
					+ "proprietário não recebe exceções e ninguém altera as próprias (422). Quem não é o proprietário só "
					+ "concede ou revoga o que tem (403). Vale no próximo login do usuário.")
	PermissoesDoUsuarioResponse definirPermissoesIndividuais(@PathVariable UUID id,
			@Valid @RequestBody DefinirPermissoesIndividuaisRequest request, Authentication autenticacao) {
		List<String> doExecutor = autenticacao.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
		return PermissoesDoUsuarioResponse.de(servico.definir(id, request.concedidas(), request.revogadas(), doExecutor));
	}

	/** Corpo do {@code PUT}; as listas são conferidas pela autorização. */
	record DefinirPermissoesIndividuaisRequest(
			@Schema(example = "[\"FINANCEIRO_VISUALIZAR\"]") List<String> concedidas,
			@Schema(example = "[\"PROCESSO_EXCLUIR\"]") List<String> revogadas) {
	}

	/** Permissões do usuário, na ordem do catálogo. */
	record PermissoesDoUsuarioResponse(UUID usuarioId, UUID grupoId, List<String> doGrupo, List<String> concedidas,
			List<String> revogadas, List<String> efetivas) {

		static PermissoesDoUsuarioResponse de(PermissoesDoUsuario permissoes) {
			return new PermissoesDoUsuarioResponse(permissoes.usuarioId(), permissoes.grupoId(), permissoes.doGrupo(),
					permissoes.concedidas(), permissoes.revogadas(), permissoes.efetivas());
		}

	}

}
