package br.com.juridora.identidade.aplicacao;

import br.com.juridora.compartilhado.excecao.AutenticacaoException;

/** A sessão chegou à duração máxima desde o login e não é mais renovada (ADR-018). */
public class SessaoExpiradaException extends AutenticacaoException {

	public SessaoExpiradaException() {
		super("sessao-expirada", "Sua sessão terminou. Entre novamente.");
	}

}
