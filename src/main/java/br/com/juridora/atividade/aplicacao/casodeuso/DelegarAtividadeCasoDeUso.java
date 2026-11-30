package br.com.juridora.atividade.aplicacao.casodeuso;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import br.com.juridora.atividade.AtividadeDelegadaEvent;
import br.com.juridora.atividade.aplicacao.consulta.DadosDaAtividade;
import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.AtividadeNaoEncontradaException;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.identidade.IdentidadeApi;
import br.com.juridora.identidade.UsuarioResumo;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Delega uma atividade a um usuário (HU19, RF19). A permissão {@code ATIVIDADE_DELEGAR} é exigida
 * na rota (RN16); por padrão a têm Proprietário, Gerente e Advogado (Matriz de Permissões). O novo
 * responsável é qualquer usuário ativo do escritório, de qualquer grupo. Delegar a quem já é o
 * responsável não é erro e não gera evento.
 */
@Service
public class DelegarAtividadeCasoDeUso {

	private final AtividadeRepositorio atividades;

	private final IdentidadeApi identidadeApi;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	DelegarAtividadeCasoDeUso(AtividadeRepositorio atividades, IdentidadeApi identidadeApi,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.atividades = atividades;
		this.identidadeApi = identidadeApi;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws AtividadeNaoEncontradaException se a atividade não existir ou for de outro escritório
	 * @throws ResponsavelNaoDelegavelException se o usuário não existir no escritório ou estiver desativado
	 * @throws br.com.juridora.atividade.dominio.modelo.AtividadeFinalizadaException se a atividade estiver concluída ou cancelada
	 */
	@Transactional
	public DadosDaAtividade delegar(UUID atividadeId, UUID responsavelId) {
		Atividade atividade = atividades.buscar(atividadeId).orElseThrow(AtividadeNaoEncontradaException::new);
		UUID anterior = atividade.getResponsavelId();
		if (!responsavelId.equals(anterior)) {
			conferirResponsavel(responsavelId);
		}
		if (atividade.delegar(responsavelId)) {
			atividade = atividades.gravar(atividade);
			eventos.publishEvent(new AtividadeDelegadaEvent(tenantContext.tenantAtual(), atividadeId,
					atividade.getTitulo(), anterior, responsavelId, tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDaAtividade.de(atividade);
	}

	private void conferirResponsavel(UUID responsavelId) {
		List<UsuarioResumo> encontrados = identidadeApi.usuarios(List.of(responsavelId));
		if (encontrados.isEmpty()) {
			throw ResponsavelNaoDelegavelException.inexistente(responsavelId);
		}
		if (!encontrados.getFirst().ativo()) {
			throw ResponsavelNaoDelegavelException.desativado(responsavelId);
		}
	}

}
