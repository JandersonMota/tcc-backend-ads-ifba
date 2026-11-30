package br.com.juridora.atividade.adaptador.entrada.web;

import java.util.UUID;

import br.com.juridora.atividade.aplicacao.consulta.ConsultarAtividadesCasoDeUso;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.springframework.stereotype.Component;

/**
 * Regra de acesso por recurso usada no {@code @PreAuthorize} da mudança de status (HU20):
 * {@code hasAuthority('ATIVIDADE_EDITAR') or @responsavelDaAtividade.eh(#id)}. O responsável muda
 * o status da própria atividade mesmo sem a permissão. O usuário vem do token (contexto da
 * requisição); atividade de outro escritório nunca é dele.
 * <p>
 * Pública porque o SpEL chama o método por reflexão; é a única regra de recurso aceita pelo
 * {@code ControleDeAcessoTest}.
 */
@Component("responsavelDaAtividade")
public class ResponsavelDaAtividade {

	private final ConsultarAtividadesCasoDeUso consultar;

	private final TenantContext tenantContext;

	ResponsavelDaAtividade(ConsultarAtividadesCasoDeUso consultar, TenantContext tenantContext) {
		this.consultar = consultar;
		this.tenantContext = tenantContext;
	}

	/** O usuário da requisição é o responsável pela atividade? */
	public boolean eh(UUID atividadeId) {
		return tenantContext.usuarioOpcional().map(usuario -> consultar.ehResponsavel(atividadeId, usuario))
				.orElse(false);
	}

}
