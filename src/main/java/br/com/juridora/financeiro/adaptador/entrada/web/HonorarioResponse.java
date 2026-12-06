package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.consulta.DadosDoHonorario;
import br.com.juridora.financeiro.dominio.modelo.TipoHonorario;
import org.jspecify.annotations.Nullable;

/**
 * Honorário nas respostas (HU22); o valor vem com duas casas decimais (RN22) e o contratoId (HU31)
 * pode ser nulo.
 */
record HonorarioResponse(UUID id, UUID clienteId, UUID processoId, TipoHonorario tipo, BigDecimal valor,
		String descricao, @Nullable UUID contratoId, @Nullable UUID criadoPor, Instant criadoEm, Instant atualizadoEm) {

	static HonorarioResponse de(DadosDoHonorario honorario) {
		return new HonorarioResponse(honorario.id(), honorario.clienteId(), honorario.processoId(), honorario.tipo(),
				honorario.valor(), honorario.descricao(), honorario.contratoId(), honorario.criadoPor(),
				honorario.criadoEm(), honorario.atualizadoEm());
	}

}
