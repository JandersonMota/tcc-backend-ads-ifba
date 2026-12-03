package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.ValidacaoException;

/** Validação do nome dos cadastros do financeiro (categoria e centro de custo, HU31). */
final class Nomes {

	private Nomes() {
	}

	/**
	 * @param doQue complemento da mensagem (ex.: "da categoria")
	 * @return o nome sem espaços nas pontas
	 * @throws ValidacaoException se estiver vazio ou passar do tamanho
	 */
	static String validar(String nome, String doQue, int tamanho) {
		String limpo = nome == null ? "" : nome.strip();
		if (limpo.isEmpty()) {
			throw new ValidacaoException("O nome " + doQue + " é obrigatório.");
		}
		if (limpo.length() > tamanho) {
			throw new ValidacaoException("O nome " + doQue + " deve ter até " + tamanho + " caracteres.");
		}
		return limpo;
	}

}
