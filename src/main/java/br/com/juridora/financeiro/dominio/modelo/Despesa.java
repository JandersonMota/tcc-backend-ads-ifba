package br.com.juridora.financeiro.dominio.modelo;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Saída do caixa (RF27): gerada pelo pagamento de uma conta a pagar (RN19, HU24) ou avulsa (HU25).
 */
@Entity
@Table(name = "despesa")
public class Despesa extends Lancamento {

	protected Despesa() {
	}

	/** A despesa do pagamento de uma conta a pagar (RN19). */
	public static Despesa doPagamento(ContaPagar conta, Pagamento pagamento) {
		return new Despesa(conta, pagamento);
	}

	/**
	 * Despesa avulsa (HU25).
	 *
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 */
	public static Despesa avulsa(String descricao, Dinheiro valor, LocalDate data, LocalDate hoje) {
		return new Despesa(descricao, valor, data, hoje);
	}

	private Despesa(Conta conta, Pagamento pagamento) {
		super(conta, pagamento);
	}

	private Despesa(String descricao, Dinheiro valor, LocalDate data, LocalDate hoje) {
		super(descricao, valor, data, hoje);
	}

}
