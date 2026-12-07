package br.com.juridora.processo.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import br.com.juridora.processo.aplicacao.consulta.DadosProcesso;
import br.com.juridora.processo.dominio.modelo.StatusProcesso;
import org.jspecify.annotations.Nullable;

/**
 * Processo nas respostas de {@code /api/processos} (HU14). O número CNJ vem formatado
 * ({@code NNNNNNN-DD.AAAA.J.TR.OOOO}) e o tribunal é a sigla derivada dele; campos não
 * informados são {@code null}. {@code clientes} traz os vinculados (HU15) em ordem de nome,
 * ativos e desativados, para a lista mostrar quem é o cliente; vazio se não houver.
 */
record ProcessoResponse(UUID id, String numeroCnj, String tribunal, @Nullable String comarca, @Nullable String vara,
		@Nullable String classe, @Nullable String assunto, @Nullable BigDecimal valorCausa,
		@Nullable LocalDate dataDistribuicao, StatusProcesso status, Instant cadastradoEm,
		List<ClienteDoProcesso> clientes) {

	record ClienteDoProcesso(UUID id, String nome) {
	}

	static ProcessoResponse de(DadosProcesso processo) {
		return new ProcessoResponse(processo.id(), processo.numeroCnj(), processo.tribunal(), processo.comarca(),
				processo.vara(), processo.classe(), processo.assunto(), processo.valorCausa(),
				processo.dataDistribuicao(), processo.status(), processo.cadastradoEm(),
				processo.clientes().stream().map(cliente -> new ClienteDoProcesso(cliente.id(), cliente.nome()))
						.toList());
	}

}
