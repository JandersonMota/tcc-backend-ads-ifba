package br.com.juridora.processo.adaptador.entrada.web;

import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.processo.aplicacao.consulta.DadosDoPrazo;
import br.com.juridora.processo.dominio.modelo.PrioridadePrazo;
import br.com.juridora.processo.dominio.modelo.StatusPrazo;
import org.jspecify.annotations.Nullable;

/** Prazo do processo nas respostas (HU27); {@code vencido} é pendente com a data final já passada. */
record PrazoResponse(UUID id, UUID processoId, String descricao, UUID responsavelId, @Nullable LocalDate dataInicio,
		LocalDate dataFim, PrioridadePrazo prioridade, StatusPrazo status, boolean vencido) {

	static PrazoResponse de(DadosDoPrazo prazo) {
		return new PrazoResponse(prazo.id(), prazo.processoId(), prazo.descricao(), prazo.responsavelId(),
				prazo.dataInicio(), prazo.dataFim(), prazo.prioridade(), prazo.status(), prazo.vencido());
	}

}
