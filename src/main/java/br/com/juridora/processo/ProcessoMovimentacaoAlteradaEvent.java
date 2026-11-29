package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** A data ou a descrição de uma movimentação mudou (HU16); só é publicado quando algo mudou de fato. */
public record ProcessoMovimentacaoAlteradaEvent(UUID tenantId, UUID processoId, UUID movimentacaoId,
		DadosMovimentacao anteriores, DadosMovimentacao atuais, UUID executadoPor, Instant ocorridoEm)
		implements EventoDominio {
}
