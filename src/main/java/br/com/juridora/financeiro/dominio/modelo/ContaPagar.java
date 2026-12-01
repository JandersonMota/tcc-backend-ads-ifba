package br.com.juridora.financeiro.dominio.modelo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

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

	/** Pagamentos da conta (HU24); em lote, para as listas não fazerem uma consulta por conta. */
	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	@JoinColumn(name = "conta_pagar_id", nullable = false, updatable = false)
	@BatchSize(size = 50)
	private List<Pagamento> pagamentos = new ArrayList<>();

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
	 * @throws ContaComPagamentosException se o valor ficar abaixo do que já foi pago (HU24)
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public boolean alterar(String fornecedor, String descricao, Dinheiro valor, LocalDate vencimento) {
		exigirEditavel();
		String fornecedorLimpo = validarFornecedor(fornecedor);
		validarDescricao(descricao);
		validarValorEVencimento(valor, vencimento);
		validarContraPagamentos(valor);
		Object[] antes = dados();
		preencherConta(descricao, valor, vencimento);
		this.fornecedor = fornecedorLimpo;
		atualizarQuitacao();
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

	@Override
	protected List<Pagamento> pagamentos() {
		return pagamentos;
	}

	public String getFornecedor() {
		return fornecedor;
	}

	@Override
	public String toString() {
		return "ContaPagar[id=" + getId() + ", status=" + getStatus() + "]";
	}

}
