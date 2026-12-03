package br.com.juridora.documento.adaptador.entrada.evento;

import br.com.juridora.atividade.AtividadeExcluidaEvent;
import br.com.juridora.cliente.ClienteExcluidoEvent;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.documento.aplicacao.DocumentosServico;
import br.com.juridora.documento.dominio.TipoVinculo;
import br.com.juridora.financeiro.ContratoExcluidoEvent;
import br.com.juridora.processo.ProcessoExcluidoEvent;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Cliente, processo, atividade ou contrato excluído: os documentos dele saem junto (HU33), com o
 * conteúdo apagado do armazenamento. Depois do commit da exclusão, em outra thread e no escritório
 * do evento, com entrega garantida pelo Event Publication Registry, como a auditoria (HU12). Quem
 * anexa trava o dono para leitura: o documento gravado antes da exclusão também sai aqui.
 */
@Component
class DonosExcluidosListener {

	private final DocumentosServico documentos;

	private final TenantContext tenantContext;

	DonosExcluidosListener(DocumentosServico documentos, TenantContext tenantContext) {
		this.documentos = documentos;
		this.tenantContext = tenantContext;
	}

	@Async
	@TransactionalEventListener
	void aoExcluirCliente(ClienteExcluidoEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(),
				() -> { documentos.excluirDoDono(TipoVinculo.CLIENTE, evento.clienteId()); });
	}

	@Async
	@TransactionalEventListener
	void aoExcluirProcesso(ProcessoExcluidoEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(),
				() -> { documentos.excluirDoDono(TipoVinculo.PROCESSO, evento.processoId()); });
	}

	@Async
	@TransactionalEventListener
	void aoExcluirAtividade(AtividadeExcluidaEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(),
				() -> { documentos.excluirDoDono(TipoVinculo.ATIVIDADE, evento.atividadeId()); });
	}

	@Async
	@TransactionalEventListener
	void aoExcluirContrato(ContratoExcluidoEvent evento) {
		tenantContext.executarComo(evento.tenantId(), evento.executadoPor(),
				() -> { documentos.excluirDoDono(TipoVinculo.CONTRATO, evento.contratoId()); });
	}

}
