package br.com.juridora.processo.aplicacao.consulta;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.StatusProcesso;

/**
 * Processo como os casos de uso o expõem (HU14).
 *
 * @param numeroCnj formatado ({@code NNNNNNN-DD.AAAA.J.TR.OOOO})
 */
public record DadosProcesso(UUID id, String numeroCnj, String tribunal, String comarca, String vara, String classe,
		String assunto, BigDecimal valorCausa, LocalDate dataDistribuicao, StatusProcesso status,
		Instant cadastradoEm) {

	public static DadosProcesso de(Processo processo) {
		return new DadosProcesso(processo.getId(), processo.getNumeroCnj().formatado(), processo.getTribunal(),
				processo.getComarca(), processo.getVara(), processo.getClasse(), processo.getAssunto(),
				processo.getValorCausa(), processo.getDataDistribuicao(), processo.getStatus(),
				processo.getCreatedAt());
	}

}
