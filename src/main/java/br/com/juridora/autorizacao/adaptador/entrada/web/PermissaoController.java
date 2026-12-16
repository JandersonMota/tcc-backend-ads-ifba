package br.com.juridora.autorizacao.adaptador.entrada.web;

import java.util.List;

import br.com.juridora.autorizacao.aplicacao.consulta.ConsultarGruposCasoDeUso;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Catálogo de permissões que podem ser dadas a um grupo ou a um usuário (HU09, HU30). */
@RestController
@RequestMapping("/api/permissoes")
@Tag(name = "Grupos", description = "Grupos de permissões do escritório")
class PermissaoController {

	private final ConsultarGruposCasoDeUso consultarGrupos;

	PermissaoController(ConsultarGruposCasoDeUso consultarGrupos) {
		this.consultarGrupos = consultarGrupos;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('USUARIO_PERMISSOES_CONFIGURAR')")
	List<String> listarPermissoes() {
		return consultarGrupos.catalogo();
	}

}
