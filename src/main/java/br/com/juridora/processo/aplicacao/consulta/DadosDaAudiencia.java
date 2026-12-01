package br.com.juridora.processo.aplicacao.consulta;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Audiencia;
import br.com.juridora.processo.dominio.modelo.StatusAudiencia;
import br.com.juridora.processo.dominio.modelo.TipoAudiencia;

/** Audiência do processo como os casos de uso a expõem (HU27). */
public record DadosDaAudiencia(UUID id, UUID processoId, TipoAudiencia tipo, Instant dataHora, String local,
		UUID responsavelId, String observacoes, StatusAudiencia status) {

	public static DadosDaAudiencia de(Audiencia audiencia) {
		return new DadosDaAudiencia(audiencia.getId(), audiencia.getProcessoId(), audiencia.getTipo(),
				audiencia.getDataHora(), audiencia.getLocal(), audiencia.getResponsavelId(), audiencia.getObservacoes(),
				audiencia.getStatus());
	}

}
