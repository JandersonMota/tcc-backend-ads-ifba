package br.com.juridora.escritorio.adaptador.entrada.web;

import br.com.juridora.escritorio.aplicacao.consulta.ConsultarEscritorioCasoDeUso;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * O escritório do usuário autenticado (HU05; alvo do {@code Location} do cadastro). Sem
 * identificador na rota: o escritório vem do token. Todo usuário do escritório o consulta, como o
 * perfil.
 */
@RestController
@RequestMapping("/api/escritorio")
@Tag(name = "Escritório", description = "Dados e plano do escritório do usuário autenticado")
class EscritorioController {

	private final ConsultarEscritorioCasoDeUso consultar;

	EscritorioController(ConsultarEscritorioCasoDeUso consultar) {
		this.consultar = consultar;
	}

	@GetMapping
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Consulta o meu escritório", description = "Nome, plano, situação e limites do plano.")
	EscritorioResponse consultar() {
		return EscritorioResponse.de(consultar.consultar());
	}

}
