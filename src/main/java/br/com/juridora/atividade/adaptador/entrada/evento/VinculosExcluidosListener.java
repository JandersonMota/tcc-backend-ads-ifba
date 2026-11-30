package br.com.juridora.atividade.adaptador.entrada.evento;

import br.com.juridora.atividade.aplicacao.casodeuso.DesvincularAtividadesCasoDeUso;
import br.com.juridora.cliente.ClienteExcluidoEvent;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.ProcessoExcluidoEvent;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Cliente ou processo excluído (HU13, HU14): as atividades dele perdem o vínculo (HU18). Depois
 * do commit da exclusão, em outra thread e no escritório do evento, com entrega garantida pelo
 * Event Publication Registry, como a auditoria (HU12).
 */
@Component
class VinculosExcluidosListener {

	private final DesvincularAtividadesCasoDeUso desvincular;

	private final TenantContext tenantContext;

	VinculosExcluidosListener(DesvincularAtividadesCasoDeUso desvincular, TenantContext tenantContext) {
		this.desvincular = desvincular;
		this.tenantContext = tenantContext;
	}

	@Async
	@TransactionalEventListener
	void aoExcluirCliente(ClienteExcluidoEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(),
				() -> { desvincular.desvincularCliente(evento.clienteId()); });
	}

	@Async
	@TransactionalEventListener
	void aoExcluirProcesso(ProcessoExcluidoEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(),
				() -> { desvincular.desvincularProcesso(evento.processoId()); });
	}

}
