package br.com.juridora.processo.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * O processo está suspenso ou desativado, e as movimentações só mudam em processo ativo (HU16,
 * decisão do autor em 29/11/2026). Ler continua valendo em qualquer status.
 */
public class ProcessoNaoAtivoException extends RegraNegocioException {

	public ProcessoNaoAtivoException(StatusProcesso status) {
		super("processo-nao-ativo", "O processo está " + status.name().toLowerCase(java.util.Locale.ROOT)
				+ ": movimentações só são registradas, editadas ou removidas em processo ativo. "
				+ "Reative o processo para continuar.");
	}

}
