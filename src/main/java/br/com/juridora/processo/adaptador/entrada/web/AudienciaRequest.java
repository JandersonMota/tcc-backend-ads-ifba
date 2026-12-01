package br.com.juridora.processo.adaptador.entrada.web;

import java.time.OffsetDateTime;
import java.util.UUID;

import br.com.juridora.processo.aplicacao.comando.SalvarAudienciaComando;
import br.com.juridora.processo.dominio.modelo.Audiencia;
import br.com.juridora.processo.dominio.modelo.TipoAudiencia;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corpo de {@code POST /api/processos/{id}/audiencias} e {@code PUT .../audiencias/{audienciaId}}
 * (HU27). A edição substitui os dados inteiros (redesignar é mudar {@code dataHora}); o status
 * muda pelas rotas de ação.
 */
record AudienciaRequest(
		@Schema(description = "CONCILIACAO, MEDIACAO, INSTRUCAO, JULGAMENTO, INSTRUCAO_E_JULGAMENTO, UNA, "
				+ "JUSTIFICACAO ou OUTRA", example = "CONCILIACAO")
		@NotNull(message = "O tipo da audiência é obrigatório.")
		TipoAudiencia tipo,

		@Schema(description = "Data e hora com fuso (ISO 8601)", example = "2026-12-10T14:30:00-03:00")
		@NotNull(message = "A data e hora da audiência são obrigatórias.")
		OffsetDateTime dataHora,

		@Schema(description = "Endereço, sala ou link da sessão virtual; opcional", example = "Sala 3, Fórum Ruy Barbosa")
		@Size(max = Audiencia.TAMANHO_LOCAL, message = "O local da audiência deve ter até {max} caracteres.")
		String local,

		@Schema(description = "Usuário ativo do escritório; sem informar, quem agenda (na edição, mantém o atual)")
		UUID responsavelId,

		@Size(max = Audiencia.TAMANHO_OBSERVACOES, message = "As observações da audiência devem ter até {max} caracteres.")
		String observacoes) {

	SalvarAudienciaComando paraComando() {
		return new SalvarAudienciaComando(tipo, dataHora == null ? null : dataHora.toInstant(), local, responsavelId,
				observacoes);
	}

}
