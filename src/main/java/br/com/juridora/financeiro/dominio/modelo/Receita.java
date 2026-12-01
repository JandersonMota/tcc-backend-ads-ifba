package br.com.juridora.financeiro.dominio.modelo;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Entrada no caixa (RF26): gerada pelo recebimento de uma conta a receber (RN19, HU24) ou avulsa
 * (HU25).
 */
@Entity
@Table(name = "receita")
public class Receita extends Lancamento {

	protected Receita() {
	}

	/** A receita do recebimento de uma conta a receber (RN19). */
	public static Receita doRecebimento(ContaReceber conta, Pagamento pagamento) {
		return new Receita(conta, pagamento);
	}

	/**
	 * Receita avulsa (HU25).
	 *
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 */
	public static Receita avulsa(String descricao, Dinheiro valor, LocalDate data, LocalDate hoje) {
		return new Receita(descricao, valor, data, hoje);
	}

	private Receita(Conta conta, Pagamento pagamento) {
		super(conta, pagamento);
	}

	private Receita(String descricao, Dinheiro valor, LocalDate data, LocalDate hoje) {
		super(descricao, valor, data, hoje);
	}

}
