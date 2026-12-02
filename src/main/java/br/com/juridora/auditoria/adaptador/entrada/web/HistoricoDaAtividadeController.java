package br.com.juridora.auditoria.adaptador.entrada.web;

import java.util.UUID;

import br.com.juridora.auditoria.aplicacao.ConsultarHistoricoDaAtividadeServico;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Histórico de alterações da atividade (HU29, RF23), respondido pela auditoria, dona dos
 * registros (o módulo atividade não depende da auditoria). Exige só {@code ATIVIDADE_VISUALIZAR}:
 * quem vê a atividade vê o histórico dela, sem precisar de {@code AUDITORIA_VISUALIZAR}.
 */
@RestController
@Tag(name = "Atividades", description = "Atividades do escritório, ligadas ou não a cliente e processo")
class HistoricoDaAtividadeController {

	private final ConsultarHistoricoDaAtividadeServico consultar;

	HistoricoDaAtividadeController(ConsultarHistoricoDaAtividadeServico consultar) {
		this.consultar = consultar;
	}

	@GetMapping("/api/atividades/{id}/historico")
	@PreAuthorize("hasAuthority('ATIVIDADE_VISUALIZAR')")
	@Operation(summary = "Histórico de alterações da atividade",
			description = "Do mais recente para o mais antigo: quem, quando, a ação e os valores antes e depois, "
					+ "inclusive delegações, mudanças de status e comentários. Vem do registro de auditoria, gravado "
					+ "logo depois de cada mudança. sort é ignorado.")
	PagedModel<RegistroAuditoriaResponse> consultar(@PathVariable UUID id,
			@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		Pageable semOrdenacao = PageRequest.of(pagina.getPageNumber(), pagina.getPageSize());
		return new PagedModel<>(consultar.consultar(id, semOrdenacao).map(RegistroAuditoriaResponse::de));
	}

}
