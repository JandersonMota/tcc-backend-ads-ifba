package br.com.juridora.portabilidade.dominio;

import br.com.juridora.compartilhado.excecao.ConflitoException;

/** O escritório já tem um backup ou uma exportação sendo gerado (uma por vez). */
public class PortabilidadeEmAndamentoException extends ConflitoException {

	public PortabilidadeEmAndamentoException() {
		super("portabilidade-em-andamento",
				"Já há um backup ou uma exportação sendo gerado. Aguarde terminar para pedir outro.");
	}

}
