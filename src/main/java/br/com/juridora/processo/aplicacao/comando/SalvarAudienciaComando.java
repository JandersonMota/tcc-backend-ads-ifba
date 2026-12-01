package br.com.juridora.processo.aplicacao.comando;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.TipoAudiencia;

/**
 * Dados de uma audiência para agendar ou substituir (HU27); o domínio valida.
 *
 * @param responsavelId {@code null}: quem agenda é o responsável; na edição, mantém o atual
 */
public record SalvarAudienciaComando(TipoAudiencia tipo, Instant dataHora, String local, UUID responsavelId,
		String observacoes) {
}
