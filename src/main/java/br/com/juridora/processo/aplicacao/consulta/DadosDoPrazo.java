package br.com.juridora.processo.aplicacao.consulta;

import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Prazo;
import br.com.juridora.processo.dominio.modelo.PrioridadePrazo;
import br.com.juridora.processo.dominio.modelo.StatusPrazo;

/**
 * Prazo do processo como os casos de uso o expõem (HU27).
 *
 * @param vencido pendente com a data final antes de hoje (fuso dos escritórios)
 */
public record DadosDoPrazo(UUID id, UUID processoId, String descricao, UUID responsavelId, LocalDate dataInicio,
		LocalDate dataFim, PrioridadePrazo prioridade, StatusPrazo status, boolean vencido) {

	public static DadosDoPrazo de(Prazo prazo, LocalDate hoje) {
		return new DadosDoPrazo(prazo.getId(), prazo.getProcessoId(), prazo.getDescricao(), prazo.getResponsavelId(),
				prazo.getDataInicio(), prazo.getDataFim(), prazo.getPrioridade(), prazo.getStatus(),
				prazo.vencido(hoje));
	}

}
