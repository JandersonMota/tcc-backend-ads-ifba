package br.com.juridora.atividade.adaptador.entrada.web;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import br.com.juridora.atividade.aplicacao.casodeuso.AlterarEquipeCasoDeUso;
import br.com.juridora.atividade.aplicacao.casodeuso.CriarEquipeCasoDeUso;
import br.com.juridora.atividade.aplicacao.casodeuso.ExcluirEquipeCasoDeUso;
import br.com.juridora.atividade.aplicacao.consulta.ConsultarEquipesCasoDeUso;
import br.com.juridora.atividade.aplicacao.consulta.DadosDaEquipe;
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
 * Equipes do escritório (HU28, RF21). Ver exige {@code ATIVIDADE_VISUALIZAR} (quem vê as
 * atividades vê para quem elas podem ir); criar, {@code EQUIPE_CRIAR}; editar,
 * {@code EQUIPE_EDITAR}; excluir, {@code EQUIPE_EXCLUIR}; definir os membros, {@code EQUIPE_MEMBROS_DEFINIR} (por
 * padrão, Proprietário e Gerente). Delegar a uma equipe é
 * {@code POST /api/atividades/{id}/delegar}. Equipe de outro escritório responde 404.
 */
@RestController
@RequestMapping("/api/equipes")
@Tag(name = "Equipes", description = "Equipes do escritório, que recebem atividades delegadas")
class EquipeController {

	private final ConsultarEquipesCasoDeUso consultar;

	private final CriarEquipeCasoDeUso criar;

	private final AlterarEquipeCasoDeUso alterar;

	private final ExcluirEquipeCasoDeUso excluir;

	EquipeController(ConsultarEquipesCasoDeUso consultar, CriarEquipeCasoDeUso criar, AlterarEquipeCasoDeUso alterar,
			ExcluirEquipeCasoDeUso excluir) {
		this.consultar = consultar;
		this.criar = criar;
		this.alterar = alterar;
		this.excluir = excluir;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('ATIVIDADE_VISUALIZAR')")
	@Operation(summary = "Lista as equipes", description = "Em ordem de nome, com os membros (ativos e desativados).")
	List<EquipeResponse> listar() {
		return consultar.listar().stream().map(EquipeResponse::de).toList();
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('ATIVIDADE_VISUALIZAR')")
	EquipeResponse buscar(@PathVariable UUID id) {
		return EquipeResponse.de(consultar.buscar(id));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('EQUIPE_CRIAR')")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Cria uma equipe",
			description = "Nome único no escritório (409). Membros opcionais, todos usuários ativos (422).")
	ResponseEntity<EquipeResponse> criar(@Valid @RequestBody CriarEquipeRequest request) {
		DadosDaEquipe nova = criar.criar(request.nome(), request.descricao(), request.membroIds());
		return ResponseEntity.created(URI.create("/api/equipes/" + nova.id())).body(EquipeResponse.de(nova));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('EQUIPE_EDITAR')")
	@Operation(summary = "Substitui o nome e a descrição da equipe")
	EquipeResponse alterar(@PathVariable UUID id, @Valid @RequestBody AlterarEquipeRequest request) {
		return EquipeResponse.de(alterar.alterar(id, request.nome(), request.descricao()));
	}

	@PutMapping("/{id}/membros")
	@PreAuthorize("hasAuthority('EQUIPE_MEMBROS_DEFINIR')")
	@Operation(summary = "Substitui os membros da equipe",
			description = "Conjunto inteiro; [] retira todos. Membro novo precisa ser usuário ativo (422); quem já "
					+ "era continua, mesmo desativado. Quem sai continua responsável pelas atividades que assumiu.")
	EquipeResponse definirMembros(@PathVariable UUID id, @Valid @RequestBody DefinirMembrosRequest request) {
		return EquipeResponse.de(alterar.definirMembros(id, request.membroIds()));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAuthority('EQUIPE_EXCLUIR')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui a equipe",
			description = "Com atividade na fila (sem responsável) → 422. As demais atividades perdem a equipe e "
					+ "continuam com o responsável.")
	void excluir(@PathVariable UUID id) {
		excluir.excluir(id);
	}

}
