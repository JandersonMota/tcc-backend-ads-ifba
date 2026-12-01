package br.com.juridora.processo.dominio.modelo;

import java.util.Locale;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * O processo está suspenso ou desativado, e a operação só vale em processo ativo: movimentações
 * (HU16, decisão do autor em 29/11/2026) e o agendamento de prazos e audiências (HU27). Ler
 * continua valendo em qualquer status.
 */
public class ProcessoNaoAtivoException extends RegraNegocioException {

	public ProcessoNaoAtivoException(StatusProcesso status) {
		this(status, "movimentações só são registradas, editadas ou removidas em processo ativo");
	}

	/** @param regra o que só vale em processo ativo, em minúsculas */
	public ProcessoNaoAtivoException(StatusProcesso status, String regra) {
		super("processo-nao-ativo", "O processo está " + status.name().toLowerCase(Locale.ROOT) + ": " + regra
				+ ". Reative o processo para continuar.");
	}

}
