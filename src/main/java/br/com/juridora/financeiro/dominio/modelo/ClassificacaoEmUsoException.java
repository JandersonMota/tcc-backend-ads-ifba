package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;

/**
 * A categoria ou o centro de custo ainda classifica alguma conta, receita ou despesa e não pode ser
 * excluído (HU31, 422): renomeie-o ou reclassifique os registros antes.
 */
public class ClassificacaoEmUsoException extends RegraNegocioException {

	private ClassificacaoEmUsoException(String codigo, String mensagem) {
		super(codigo, mensagem);
	}

	public static ClassificacaoEmUsoException categoria() {
		return new ClassificacaoEmUsoException("categoria-em-uso",
				"A categoria classifica contas, receitas ou despesas e não pode ser excluída.");
	}

	public static ClassificacaoEmUsoException centroCusto() {
		return new ClassificacaoEmUsoException("centro-custo-em-uso",
				"O centro de custo classifica contas, receitas ou despesas e não pode ser excluído.");
	}

}
