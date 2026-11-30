package br.com.juridora.atividade.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tira das atividades o cliente ou o processo excluído (HU18, decisão do autor em 29/11/2026): a
 * atividade fica, sem o vínculo. Roda depois do commit da exclusão, no escritório dela; repetir é
 * inofensivo (a entrega do evento pode se repetir). A exclusão já fica na auditoria do cliente ou
 * do processo, por isso não há evento aqui.
 */
@Service
public class DesvincularAtividadesCasoDeUso {

	private final AtividadeRepositorio atividades;

	DesvincularAtividadesCasoDeUso(AtividadeRepositorio atividades) {
		this.atividades = atividades;
	}

	@Transactional
	public int desvincularCliente(UUID clienteId) {
		return atividades.desvincularCliente(clienteId);
	}

	@Transactional
	public int desvincularProcesso(UUID processoId) {
		return atividades.desvincularProcesso(processoId);
	}

}
