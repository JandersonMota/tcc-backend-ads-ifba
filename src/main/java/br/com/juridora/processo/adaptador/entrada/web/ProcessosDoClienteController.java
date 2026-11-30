package br.com.juridora.processo.adaptador.entrada.web;

import java.util.UUID;

import br.com.juridora.processo.aplicacao.consulta.ConsultarProcessosDoClienteCasoDeUso;
import br.com.juridora.processo.dominio.modelo.FiltroProcessos;
import br.com.juridora.processo.dominio.modelo.StatusProcesso;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Processos de um cliente (HU17, RF13). Exige {@code PROCESSO_VISUALIZAR} (Especificação da API).
 * O caminho fica sob o cliente, mas o controller é do módulo processo, dono do vínculo; o cliente
 * não depende do processo. Cliente de outro escritório responde 404.
 */
@RestController
@Tag(name = "Processos", description = "Processos do escritório: cadastro, edição, status e exclusão")
class ProcessosDoClienteController {

	private final ConsultarProcessosDoClienteCasoDeUso consultar;

	ProcessosDoClienteController(ConsultarProcessosDoClienteCasoDeUso consultar) {
		this.consultar = consultar;
	}

	@GetMapping("/api/clientes/{id}/processos")
	@PreAuthorize("hasAuthority('PROCESSO_VISUALIZAR')")
	@Operation(summary = "Lista os processos do cliente",
			description = "Os processos em que o cliente está vinculado, ativo ou desativado, com a mesma resposta, "
					+ "filtros (busca, status) e ordenação de GET /api/processos.")
	PagedModel<ProcessoResponse> listar(@PathVariable UUID id, @RequestParam(required = false) String busca,
			@RequestParam(required = false) StatusProcesso status,
			@ParameterObject @PageableDefault(size = 20) Pageable pagina) {
		return new PagedModel<>(consultar.listar(id, new FiltroProcessos(busca, status),
				ProcessoController.comOrdenacaoPermitida(pagina)).map(ProcessoResponse::de));
	}

}
