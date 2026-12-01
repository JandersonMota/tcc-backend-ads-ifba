package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.HonorarioExcluidoEvent;
import br.com.juridora.financeiro.dominio.modelo.Honorario;
import br.com.juridora.financeiro.dominio.modelo.HonorarioNaoEncontradoException;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.HonorarioRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Exclui um honorário de vez (HU22); a auditoria guarda o que ele tinha. Depois disso, o cliente e
 * o processo podem ser excluídos, se não tiverem outros honorários. Honorário com conta a receber
 * (HU23), mesmo cancelada, não sai: o honorário é travado ({@code FOR UPDATE}), como no registro das
 * contas, e a conferência enxerga a conta que chegou antes.
 */
@Service
public class ExcluirHonorarioCasoDeUso {

	private final HonorarioRepositorio honorarios;

	private final ContaReceberRepositorio contas;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	ExcluirHonorarioCasoDeUso(HonorarioRepositorio honorarios, ContaReceberRepositorio contas,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.honorarios = honorarios;
		this.contas = contas;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws HonorarioNaoEncontradoException se não existir ou for de outro escritório
	 * @throws HonorarioComContasException se o honorário tiver conta a receber (HU23)
	 */
	@Transactional
	public void excluir(UUID id) {
		Honorario honorario = honorarios.buscarParaAlterar(id).orElseThrow(HonorarioNaoEncontradoException::new);
		if (contas.existeDoHonorario(id)) {
			throw HonorarioComContasException.naExclusao();
		}
		honorarios.excluir(honorario);
		eventos.publishEvent(new HonorarioExcluidoEvent(tenantContext.tenantAtual(), id, Retratos.dados(honorario),
				tenantContext.usuarioAtual(), relogio.instant()));
	}

}
