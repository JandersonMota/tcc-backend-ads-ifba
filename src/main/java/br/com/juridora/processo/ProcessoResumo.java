package br.com.juridora.processo;

import java.util.UUID;

/**
 * Processo como os outros módulos o veem (HU18).
 *
 * @param numeroCnj número formatado ({@code NNNNNNN-DD.AAAA.J.TR.OOOO})
 * @param status    {@code ATIVO}, {@code SUSPENSO} ou {@code DESATIVADO}
 */
public record ProcessoResumo(UUID id, String numeroCnj, String status) {

	public boolean desativado() {
		return "DESATIVADO".equals(status);
	}

}
