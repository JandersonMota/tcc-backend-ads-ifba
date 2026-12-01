package br.com.juridora.processo.aplicacao.casodeuso;

import java.util.Set;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.identidade.IdentidadeApi;
import br.com.juridora.identidade.UsuarioResumo;
import org.springframework.stereotype.Component;

/**
 * Responsável de prazo e audiência (HU27): sem informar, é quem agenda (na edição, o atual); o
 * novo precisa ser usuário ativo do escritório, conferido pela API da identidade.
 */
@Component
class ConferenciaDoResponsavel {

	private final IdentidadeApi identidadeApi;

	private final TenantContext tenantContext;

	ConferenciaDoResponsavel(IdentidadeApi identidadeApi, TenantContext tenantContext) {
		this.identidadeApi = identidadeApi;
		this.tenantContext = tenantContext;
	}

	/**
	 * @param informado o responsável pedido, ou {@code null}
	 * @param atual o responsável de hoje, ou {@code null} se o item é novo
	 * @throws ResponsavelNaoVinculavelException se o responsável novo não existir ou estiver desativado
	 */
	UUID responsavel(UUID informado, UUID atual) {
		if (informado == null) {
			return atual != null ? atual : tenantContext.usuarioAtual();
		}
		if (informado.equals(atual)) {
			return informado;
		}
		UsuarioResumo usuario = identidadeApi.usuarios(Set.of(informado)).stream().findFirst()
				.orElseThrow(() -> ResponsavelNaoVinculavelException.inexistente(informado));
		if (!usuario.ativo()) {
			throw ResponsavelNaoVinculavelException.desativado(informado);
		}
		return informado;
	}

}
