package br.com.juridora.portabilidade.adaptador.entrada.evento;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.portabilidade.PortabilidadeSolicitadaEvent;
import br.com.juridora.portabilidade.aplicacao.GerarPacoteServico;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Gera o pacote depois do commit do pedido, em outra thread e no escritório de quem pediu (HU35),
 * com entrega garantida pelo Event Publication Registry: se a aplicação reiniciar antes de começar,
 * o evento é entregue de novo; se reiniciar no meio, a manutenção dá a solicitação como falha.
 */
@Component
class GerarPacoteListener {

	private final GerarPacoteServico gerar;

	private final TenantContext tenantContext;

	GerarPacoteListener(GerarPacoteServico gerar, TenantContext tenantContext) {
		this.gerar = gerar;
		this.tenantContext = tenantContext;
	}

	@Async
	@TransactionalEventListener
	void aoSolicitar(PortabilidadeSolicitadaEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(),
				() -> { gerar.gerar(evento.solicitacaoId()); });
	}

}
