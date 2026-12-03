package br.com.juridora.notificacao.adaptador.entrada.evento;

import br.com.juridora.atividade.AtividadeComentadaEvent;
import br.com.juridora.atividade.AtividadeDelegadaEvent;
import br.com.juridora.atividade.AtividadeExcluidaEvent;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.notificacao.aplicacao.GerarNotificacoesServico;
import br.com.juridora.notificacao.dominio.EntidadeNotificada;
import br.com.juridora.processo.ProcessoAudienciaAgendadaEvent;
import br.com.juridora.processo.ProcessoAudienciaAlteradaEvent;
import br.com.juridora.processo.ProcessoAudienciaRemovidaEvent;
import br.com.juridora.processo.ProcessoExcluidoEvent;
import br.com.juridora.processo.ProcessoPrazoAlteradoEvent;
import br.com.juridora.processo.ProcessoPrazoRegistradoEvent;
import br.com.juridora.processo.ProcessoPrazoRemovidoEvent;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Gera as notificações a partir dos eventos de atividades e da agenda do processo, e as apaga junto
 * com o que elas apontam (HU34). Depois do commit de quem publicou, em outra thread e no escritório
 * do evento, com entrega garantida pelo Event Publication Registry, como a auditoria (HU12).
 */
@Component
class NotificacoesListener {

	private final GerarNotificacoesServico gerar;

	private final TenantContext tenantContext;

	NotificacoesListener(GerarNotificacoesServico gerar, TenantContext tenantContext) {
		this.gerar = gerar;
		this.tenantContext = tenantContext;
	}

	@Async
	@TransactionalEventListener
	void aoDelegarAtividade(AtividadeDelegadaEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.delegadoPor(), () -> { gerar.aoDelegarAtividade(evento); });
	}

	@Async
	@TransactionalEventListener
	void aoComentarAtividade(AtividadeComentadaEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.autorId(), () -> { gerar.aoComentarAtividade(evento); });
	}

	@Async
	@TransactionalEventListener
	void aoRegistrarPrazo(ProcessoPrazoRegistradoEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(), () -> { gerar.aoRegistrarPrazo(evento); });
	}

	@Async
	@TransactionalEventListener
	void aoAlterarPrazo(ProcessoPrazoAlteradoEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(), () -> { gerar.aoAlterarPrazo(evento); });
	}

	@Async
	@TransactionalEventListener
	void aoAgendarAudiencia(ProcessoAudienciaAgendadaEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(),
				() -> { gerar.aoAgendarAudiencia(evento); });
	}

	@Async
	@TransactionalEventListener
	void aoAlterarAudiencia(ProcessoAudienciaAlteradaEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(),
				() -> { gerar.aoAlterarAudiencia(evento); });
	}

	@Async
	@TransactionalEventListener
	void aoExcluirAtividade(AtividadeExcluidaEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(),
				() -> { gerar.removerDaEntidade(EntidadeNotificada.ATIVIDADE, evento.atividadeId()); });
	}

	@Async
	@TransactionalEventListener
	void aoExcluirProcesso(ProcessoExcluidoEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(),
				() -> { gerar.removerDaEntidade(EntidadeNotificada.PROCESSO, evento.processoId()); });
	}

	@Async
	@TransactionalEventListener
	void aoRemoverPrazo(ProcessoPrazoRemovidoEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(),
				() -> { gerar.removerDoItem(evento.prazoId()); });
	}

	@Async
	@TransactionalEventListener
	void aoRemoverAudiencia(ProcessoAudienciaRemovidaEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(),
				() -> { gerar.removerDoItem(evento.audienciaId()); });
	}

}
