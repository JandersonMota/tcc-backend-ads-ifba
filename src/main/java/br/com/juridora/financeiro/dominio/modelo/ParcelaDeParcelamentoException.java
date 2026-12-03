package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * HU31: a parcela pode ser editada e cancelada sozinha, mas não é excluída (sai com o parcelamento
 * inteiro, sem buracos na numeração) nem muda de cliente ou de honorário (decisão do autor em
 * 03/12/2026).
 */
public class ParcelaDeParcelamentoException extends RegraNegocioException {

	private ParcelaDeParcelamentoException(String mensagem) {
		super("parcela-de-parcelamento", mensagem);
	}

	static ParcelaDeParcelamentoException naExclusao() {
		return new ParcelaDeParcelamentoException("A conta é uma parcela e só sai com o parcelamento inteiro."
				+ " Cancele a parcela ou exclua o parcelamento.");
	}

	static ParcelaDeParcelamentoException nosVinculos() {
		return new ParcelaDeParcelamentoException("A parcela mantém o cliente e o honorário do parcelamento.");
	}

}
