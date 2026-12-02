package br.com.juridora.financeiro.dominio.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

/**
 * Entrada ou saída do caixa: base de {@link Receita} e {@link Despesa}. Pode ser gerada por um
 * pagamento de conta (RN19, HU24, com o {@code pagamentoId}) ou avulsa (HU25). A gerada só sai pelo
 * estorno do pagamento; a avulsa é editada e excluída à vontade. A data é a do caixa: nunca futura
 * (o previsto é conta a receber ou a pagar).
 */
@MappedSuperclass
public abstract class Lancamento extends EntidadeTenant {

	@Column(nullable = false, length = Conta.TAMANHO_DESCRICAO)
	private String descricao;

	@Column(nullable = false, precision = 15, scale = 2)
	private BigDecimal valor;

	@Column(nullable = false)
	private LocalDate data;

	@Column(name = "pagamento_id", updatable = false)
	private UUID pagamentoId;

	/** Categoria do tipo do lançamento, opcional (HU31). */
	@Column(name = "categoria_id")
	private UUID categoriaId;

	/** Centro de custo, opcional (HU31). */
	@Column(name = "centro_custo_id")
	private UUID centroCustoId;

	protected Lancamento() {
	}

	/**
	 * O lançamento de um pagamento: a descrição e a classificação da conta (HU31), o valor e a data do
	 * pagamento.
	 */
	protected Lancamento(Conta conta, Pagamento pagamento) {
		this.descricao = conta.getDescricao();
		this.valor = pagamento.getValor().valor();
		this.data = pagamento.getData();
		this.pagamentoId = pagamento.getId();
		this.categoriaId = conta.getClassificacao().categoriaId();
		this.centroCustoId = conta.getClassificacao().centroCustoId();
	}

	/**
	 * Lançamento avulso (HU25).
	 *
	 * @param hoje para recusar data futura
	 * @throws ValidacaoException se algum dado for inválido
	 */
	protected Lancamento(String descricao, Dinheiro valor, LocalDate data, LocalDate hoje) {
		preencher(descricao, valor, data, hoje);
	}

	/**
	 * Substitui os dados do lançamento avulso.
	 *
	 * @return {@code true} se algum dado mudou
	 * @throws LancamentoDePagamentoException se ele foi gerado por um pagamento
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public boolean alterar(String descricao, Dinheiro valor, LocalDate data, LocalDate hoje) {
		exigirAvulso();
		Object[] antes = { this.descricao, this.valor, this.data };
		preencher(descricao, valor, data, hoje);
		return !Arrays.equals(antes, new Object[] { this.descricao, this.valor, this.data });
	}

	/** @throws LancamentoDePagamentoException se ele foi gerado por um pagamento (só sai pelo estorno) */
	public void exigirAvulso() {
		if (pagamentoId != null) {
			throw new LancamentoDePagamentoException();
		}
	}

	public boolean avulso() {
		return pagamentoId == null;
	}

	/**
	 * Troca a categoria e o centro de custo (HU31). Na avulsa, quem chama confere se existem e se a
	 * categoria é do tipo do lançamento; a gerada por pagamento segue a da conta.
	 *
	 * @return {@code true} se algo mudou
	 */
	public boolean classificar(Classificacao classificacao) {
		Classificacao nova = classificacao == null ? Classificacao.NENHUMA : classificacao;
		if (nova.equals(getClassificacao())) {
			return false;
		}
		this.categoriaId = nova.categoriaId();
		this.centroCustoId = nova.centroCustoId();
		return true;
	}

	public Classificacao getClassificacao() {
		return new Classificacao(categoriaId, centroCustoId);
	}

	private void preencher(String descricao, Dinheiro valor, LocalDate data, LocalDate hoje) {
		if (descricao == null || descricao.isBlank()) {
			throw new ValidacaoException("A descrição do lançamento é obrigatória.");
		}
		String descricaoLimpa = descricao.strip();
		if (descricaoLimpa.length() > Conta.TAMANHO_DESCRICAO) {
			throw new ValidacaoException(
					"A descrição do lançamento deve ter até " + Conta.TAMANHO_DESCRICAO + " caracteres.");
		}
		if (valor == null || !valor.positivo()) {
			throw new ValidacaoException("O valor do lançamento deve ser maior que zero.");
		}
		if (data == null) {
			throw new ValidacaoException("A data do lançamento é obrigatória.");
		}
		if (data.isAfter(hoje)) {
			throw new ValidacaoException("A data do lançamento não pode ser futura.");
		}
		this.descricao = descricaoLimpa;
		this.valor = valor.valor();
		this.data = data;
	}

	public String getDescricao() {
		return descricao;
	}

	public Dinheiro getValor() {
		return new Dinheiro(valor);
	}

	public LocalDate getData() {
		return data;
	}

	/** O pagamento que gerou o lançamento, ou {@code null} se ele é avulso. */
	public UUID getPagamentoId() {
		return pagamentoId;
	}

}
