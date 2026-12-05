package br.com.juridora.processo.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.processo.aplicacao.consulta.DadosProcesso;
import br.com.juridora.processo.dominio.modelo.StatusProcesso;
import org.jspecify.annotations.Nullable;

/**
 * Processo nas respostas de {@code /api/processos} (HU14). O número CNJ vem formatado
 * ({@code NNNNNNN-DD.AAAA.J.TR.OOOO}) e o tribunal é a sigla derivada dele; campos não
 * informados são {@code null}.
 */
record ProcessoResponse(UUID id, String numeroCnj, String tribunal, @Nullable String comarca, @Nullable String vara,
		@Nullable String classe, @Nullable String assunto, @Nullable BigDecimal valorCausa,
		@Nullable LocalDate dataDistribuicao, StatusProcesso status, Instant cadastradoEm) {

	static ProcessoResponse de(DadosProcesso processo) {
		return new ProcessoResponse(processo.id(), processo.numeroCnj(), processo.tribunal(), processo.comarca(),
				processo.vara(), processo.classe(), processo.assunto(), processo.valorCausa(),
				processo.dataDistribuicao(), processo.status(), processo.cadastradoEm());
	}

}
