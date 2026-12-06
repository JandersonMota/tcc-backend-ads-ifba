package br.com.juridora.processo.adaptador.entrada.web;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import br.com.juridora.processo.aplicacao.casodeuso.AdicionarParteCasoDeUso;
import br.com.juridora.processo.aplicacao.casodeuso.AlterarParteCasoDeUso;
import br.com.juridora.processo.aplicacao.casodeuso.DefinirAdvogadosDoProcessoCasoDeUso;
import br.com.juridora.processo.aplicacao.casodeuso.DefinirClientesDoProcessoCasoDeUso;
import br.com.juridora.processo.aplicacao.casodeuso.RemoverParteCasoDeUso;
import br.com.juridora.processo.aplicacao.consulta.ConsultarEnvolvidosCasoDeUso;
import br.com.juridora.processo.aplicacao.consulta.DadosDaParte;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Envolvidos do processo (HU15): clientes, advogados responsáveis e partes. Ler exige
 * {@code PROCESSO_VISUALIZAR}; mudar, {@code PROCESSO_EDITAR} (Matriz de Permissões: processos
 * incluem as partes). O escritório vem do token; processo de outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/processos/{id}")
@Tag(name = "Envolvidos do processo", description = "Clientes, advogados responsáveis e partes do processo")
class EnvolvidosController {

	private final ConsultarEnvolvidosCasoDeUso consultar;

	private final DefinirClientesDoProcessoCasoDeUso definirClientes;

	private final DefinirAdvogadosDoProcessoCasoDeUso definirAdvogados;

	private final AdicionarParteCasoDeUso adicionarParte;

	private final AlterarParteCasoDeUso alterarParte;

	private final RemoverParteCasoDeUso removerParte;

	EnvolvidosController(ConsultarEnvolvidosCasoDeUso consultar, DefinirClientesDoProcessoCasoDeUso definirClientes,
			DefinirAdvogadosDoProcessoCasoDeUso definirAdvogados, AdicionarParteCasoDeUso adicionarParte,
			AlterarParteCasoDeUso alterarParte, RemoverParteCasoDeUso removerParte) {
		this.consultar = consultar;
		this.definirClientes = definirClientes;
		this.definirAdvogados = definirAdvogados;
		this.adicionarParte = adicionarParte;
		this.alterarParte = alterarParte;
		this.removerParte = removerParte;
	}

	@GetMapping("/envolvidos")
	@PreAuthorize("hasAuthority('PROCESSO_VISUALIZAR')")
	@Operation(summary = "Clientes, advogados e partes do processo",
			description = "Clientes e advogados em ordem de nome; partes por polo (ativo, passivo, terceiro) e nome.")
	EnvolvidosResponse listarEnvolvidos(@PathVariable UUID id) {
		return EnvolvidosResponse.de(consultar.envolvidos(id));
	}

	@PutMapping("/clientes")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@Operation(summary = "Substitui os clientes do processo",
			description = "Lista completa ([] desvincula todos). Cliente novo precisa estar ativo no escritório; "
					+ "quem já estava vinculado continua, mesmo desativado.")
	List<EnvolvidosResponse.Cliente> definirClientes(@PathVariable UUID id,
			@Valid @RequestBody DefinirClientesRequest request) {
		return definirClientes.definir(id, request.clienteIds()).stream().map(EnvolvidosResponse.Cliente::de)
				.toList();
	}

	@PutMapping("/advogados")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@Operation(summary = "Substitui os advogados responsáveis",
			description = "Lista completa ([] retira todos). Usuário novo precisa estar ativo no escritório; "
					+ "quem já era responsável continua, mesmo desativado.")
	List<EnvolvidosResponse.Advogado> definirAdvogados(@PathVariable UUID id,
			@Valid @RequestBody DefinirAdvogadosRequest request) {
		return definirAdvogados.definir(id, request.advogadoIds()).stream().map(EnvolvidosResponse.Advogado::de)
				.toList();
	}

	@GetMapping("/partes")
	@PreAuthorize("hasAuthority('PROCESSO_VISUALIZAR')")
	List<ParteResponse> listarPartes(@PathVariable UUID id) {
		return consultar.partes(id).stream().map(ParteResponse::de).toList();
	}

	@PostMapping("/partes")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	ResponseEntity<ParteResponse> adicionarParte(@PathVariable UUID id, @Valid @RequestBody ParteRequest request) {
		DadosDaParte nova = adicionarParte.adicionar(id, request.paraComando());
		return ResponseEntity.created(URI.create("/api/processos/" + id + "/partes/" + nova.id()))
				.body(ParteResponse.de(nova));
	}

	@PutMapping("/partes/{parteId}")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	ParteResponse alterarParte(@PathVariable UUID id, @PathVariable UUID parteId,
			@Valid @RequestBody ParteRequest request) {
		return ParteResponse.de(alterarParte.alterar(id, parteId, request.paraComando()));
	}

	@DeleteMapping("/partes/{parteId}")
	@PreAuthorize("hasAuthority('PROCESSO_EDITAR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void removerParte(@PathVariable UUID id, @PathVariable UUID parteId) {
		removerParte.remover(id, parteId);
	}

}
