package br.com.juridora.processo;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EventoDominio;

/** Uma movimentação entrou na linha do tempo do processo (HU16). */
public record ProcessoMovimentacaoRegistradaEvent(UUID tenantId, UUID processoId, UUID movimentacaoId,
		DadosMovimentacao dados, UUID executadoPor, Instant ocorridoEm) implements EventoDominio {
}
