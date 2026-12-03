package br.com.juridora.financeiro.dominio.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * Parcelamento de uma conta (HU31, RF35): divide um valor total em {@value #MINIMO_DE_PARCELAS} a
 * {@value #MAXIMO_DE_PARCELAS} contas a receber ou a pagar, com vencimentos mensais a partir do
 * primeiro. Agregado do módulo financeiro; as parcelas são contas comuns (agregados próprios) que
 * apontam para ele pelo ID e guardam o número.
 * <p>
 * Decisões do autor (03/12/2026): a diferença de centavos fica na primeira parcela; cada parcela
 * pode ser editada e cancelada sozinha, mas só o parcelamento inteiro é excluído. O parcelamento
 * guarda o que foi informado ao parcelar e não muda depois.
 */
@Entity
@Table(name = "parcelamento")
public class Parcelamento extends EntidadeTenant {

	public static final int MINIMO_DE_PARCELAS = 2;

	public static final int MAXIMO_DE_PARCELAS = 120;

	/** Cabe o sufixo {@code " (120/120)"} na descrição de cada conta. */
	public static final int TAMANHO_DESCRICAO = Conta.TAMANHO_DESCRICAO - 10;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10, updatable = false)
	private TipoParcelamento tipo;

	@Column(nullable = false, length = TAMANHO_DESCRICAO, updatable = false)
	private String descricao;

	@Column(name = "valor_total", nullable = false, precision = 15, scale = 2, updatable = false)
	private BigDecimal valorTotal;

	@Column(nullable = false, updatable = false)
	private short quantidade;

	@Column(name = "primeiro_vencimento", nullable = false, updatable = false)
	private LocalDate primeiroVencimento;

	protected Parcelamento() {
	}

	/**
	 * @throws ValidacaoException se algum dado for inválido, inclusive um valor que não dê ao menos
	 *                            um centavo por parcela
	 */
	public Parcelamento(TipoParcelamento tipo, String descricao, Dinheiro valorTotal, int quantidade,
			LocalDate primeiroVencimento) {
		if (tipo == null) {
			throw new ValidacaoException("O tipo do parcelamento é obrigatório.");
		}
		String descricaoLimpa = validarDescricao(descricao);
		if (valorTotal == null || !valorTotal.positivo()) {
			throw new ValidacaoException("O valor total do parcelamento deve ser maior que zero.");
		}
		if (quantidade < MINIMO_DE_PARCELAS || quantidade > MAXIMO_DE_PARCELAS) {
			throw new ValidacaoException("O parcelamento deve ter de " + MINIMO_DE_PARCELAS + " a "
					+ MAXIMO_DE_PARCELAS + " parcelas.");
		}
		if (centavos(valorTotal) < quantidade) {
			throw new ValidacaoException("O valor total não dá ao menos R$ 0.01 por parcela.");
		}
		if (primeiroVencimento == null) {
			throw new ValidacaoException("O primeiro vencimento do parcelamento é obrigatório.");
		}
		this.tipo = tipo;
		this.descricao = descricaoLimpa;
		this.valorTotal = valorTotal.valor();
		this.quantidade = (short) quantidade;
		this.primeiroVencimento = primeiroVencimento;
	}

	/**
	 * As parcelas, da primeira à última: o valor total dividido em partes iguais, com a diferença de
	 * centavos na primeira, e um vencimento por mês a partir do primeiro. Num mês mais curto, o
	 * vencimento cai no último dia (31/01 → 28/02 → 31/03).
	 */
	public List<Parcela> parcelas() {
		long total = centavos(getValorTotal());
		long base = total / quantidade;
		long resto = total % quantidade;
		List<Parcela> parcelas = new ArrayList<>(quantidade);
		for (int numero = 1; numero <= quantidade; numero++) {
			long valor = numero == 1 ? base + resto : base;
			parcelas.add(new Parcela(numero, descricao + " (" + numero + "/" + quantidade + ")",
					new Dinheiro(BigDecimal.valueOf(valor, Dinheiro.CASAS_DECIMAIS)),
					primeiroVencimento.plusMonths(numero - 1L)));
		}
		return parcelas;
	}

	private static long centavos(Dinheiro valor) {
		return valor.valor().movePointRight(Dinheiro.CASAS_DECIMAIS).longValueExact();
	}

	/** @return a descrição sem espaços nas pontas */
	private static String validarDescricao(String descricao) {
		if (descricao == null || descricao.isBlank()) {
			throw new ValidacaoException("A descrição do parcelamento é obrigatória.");
		}
		String limpa = descricao.strip();
		if (limpa.length() > TAMANHO_DESCRICAO) {
			throw new ValidacaoException("A descrição do parcelamento deve ter até " + TAMANHO_DESCRICAO
					+ " caracteres.");
		}
		return limpa;
	}

	public TipoParcelamento getTipo() {
		return tipo;
	}

	public String getDescricao() {
		return descricao;
	}

	/** O valor informado ao parcelar; as parcelas podem ser ajustadas depois. */
	public Dinheiro getValorTotal() {
		return new Dinheiro(valorTotal);
	}

	public int getQuantidade() {
		return quantidade;
	}

	public LocalDate getPrimeiroVencimento() {
		return primeiroVencimento;
	}

	@Override
	public String toString() {
		return "Parcelamento[id=" + getId() + ", tipo=" + tipo + ", quantidade=" + quantidade + "]";
	}

}
