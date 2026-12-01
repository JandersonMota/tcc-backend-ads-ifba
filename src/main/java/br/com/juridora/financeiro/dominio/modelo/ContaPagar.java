package br.com.juridora.financeiro.dominio.modelo;

import java.time.LocalDate;
import java.util.Arrays;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Conta a pagar (HU23, RF29): o que o escritório deve a um fornecedor, com vencimento. Agregado do
 * módulo financeiro; o fornecedor é texto livre (nome), como no modelo de dados.
 */
@Entity
@Table(name = "conta_pagar")
public class ContaPagar extends Conta {

	public static final int TAMANHO_FORNECEDOR = 200;

	@Column(nullable = false, length = TAMANHO_FORNECEDOR)
	private String fornecedor;

	protected ContaPagar() {
	}

	/** @throws ValidacaoException se algum dado for inválido */
	public ContaPagar(String fornecedor, String descricao, Dinheiro valor, LocalDate vencimento) {
		super(descricao, valor, vencimento);
		this.fornecedor = validarFornecedor(fornecedor);
	}

	/**
	 * Substitui os dados da conta.
	 *
	 * @return {@code true} se algum dado mudou
	 * @throws ContaNaoEditavelException se a conta estiver paga ou cancelada (RN21)
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public boolean alterar(String fornecedor, String descricao, Dinheiro valor, LocalDate vencimento) {
		exigirEditavel();
		String fornecedorLimpo = validarFornecedor(fornecedor);
		validarDescricao(descricao);
		validarValorEVencimento(valor, vencimento);
		Object[] antes = dados();
		preencherConta(descricao, valor, vencimento);
		this.fornecedor = fornecedorLimpo;
		return !Arrays.equals(antes, dados());
	}

	/** @return o fornecedor sem espaços nas pontas */
	private static String validarFornecedor(String fornecedor) {
		if (fornecedor == null || fornecedor.isBlank()) {
			throw new ValidacaoException("O fornecedor da conta a pagar é obrigatório.");
		}
		String limpo = fornecedor.strip();
		if (limpo.length() > TAMANHO_FORNECEDOR) {
			throw new ValidacaoException("O fornecedor deve ter até " + TAMANHO_FORNECEDOR + " caracteres.");
		}
		return limpo;
	}

	private Object[] dados() {
		Object[] comuns = dadosDaConta();
		Object[] todos = Arrays.copyOf(comuns, comuns.length + 1);
		todos[comuns.length] = fornecedor;
		return todos;
	}

	public String getFornecedor() {
		return fornecedor;
	}

	@Override
	public String toString() {
		return "ContaPagar[id=" + getId() + ", status=" + getStatus() + "]";
	}

}
