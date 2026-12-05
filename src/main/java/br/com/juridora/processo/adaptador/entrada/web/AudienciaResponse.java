package br.com.juridora.processo.adaptador.entrada.web;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

import br.com.juridora.processo.aplicacao.consulta.DadosDaAudiencia;
import br.com.juridora.processo.dominio.modelo.StatusAudiencia;
import br.com.juridora.processo.dominio.modelo.TipoAudiencia;
import org.jspecify.annotations.Nullable;

/** Audiência do processo nas respostas (HU27); a data e hora vêm no fuso dos escritórios. */
record AudienciaResponse(UUID id, UUID processoId, TipoAudiencia tipo, OffsetDateTime dataHora, @Nullable String local,
		UUID responsavelId, @Nullable String observacoes, StatusAudiencia status) {

	private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

	static AudienciaResponse de(DadosDaAudiencia audiencia) {
		return new AudienciaResponse(audiencia.id(), audiencia.processoId(), audiencia.tipo(),
				audiencia.dataHora().atZone(FUSO).toOffsetDateTime(), audiencia.local(), audiencia.responsavelId(),
				audiencia.observacoes(), audiencia.status());
	}

}
