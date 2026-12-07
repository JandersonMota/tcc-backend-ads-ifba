package br.com.juridora.processo.aplicacao.consulta;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.StatusProcesso;

/**
 * Processo como os casos de uso o expõem (HU14), com os clientes vinculados (HU15) resumidos.
 *
 * @param numeroCnj formatado ({@code NNNNNNN-DD.AAAA.J.TR.OOOO})
 * @param clientes  clientes vinculados, em ordem de nome
 */
public record DadosProcesso(UUID id, String numeroCnj, String tribunal, String comarca, String vara, String classe,
		String assunto, BigDecimal valorCausa, LocalDate dataDistribuicao, StatusProcesso status,
		Instant cadastradoEm, List<ClienteDoProcesso> clientes) {

	/** Cliente vinculado, só com o que a lista mostra. */
	public record ClienteDoProcesso(UUID id, String nome) {
	}

	/** @param resumos clientes do escritório em ordem de nome; ficam só os vinculados ao processo */
	public static DadosProcesso de(Processo processo, List<ClienteResumo> resumos) {
		Set<UUID> vinculados = processo.getClienteIds();
		return new DadosProcesso(processo.getId(), processo.getNumeroCnj().formatado(), processo.getTribunal(),
				processo.getComarca(), processo.getVara(), processo.getClasse(), processo.getAssunto(),
				processo.getValorCausa(), processo.getDataDistribuicao(), processo.getStatus(),
				processo.getCreatedAt(), resumos.stream()
						.filter(cliente -> vinculados.contains(cliente.id()))
						.map(cliente -> new ClienteDoProcesso(cliente.id(), cliente.nome()))
						.toList());
	}

}
