package br.com.juridora.processo.dominio.modelo;

import java.util.Locale;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * Mudança de status de prazo ou audiência fora do fluxo (HU27): cumprir um prazo cancelado,
 * cancelar uma audiência realizada, realizar uma audiência que ainda não aconteceu.
 */
public class TransicaoDeCompromissoInvalidaException extends RegraNegocioException {

	TransicaoDeCompromissoInvalidaException(String mensagem) {
		super("transicao-de-status-invalida", mensagem);
	}

	static TransicaoDeCompromissoInvalidaException de(String oQue, Enum<?> atual, Enum<?> acao) {
		return new TransicaoDeCompromissoInvalidaException("Não é possível " + acao.name().toLowerCase(Locale.ROOT)
				+ " " + oQue + " " + atual.name().toLowerCase(Locale.ROOT) + ".");
	}

}
