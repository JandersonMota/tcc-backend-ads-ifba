package br.com.juridora.financeiro.dominio.modelo;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Saída do caixa (RF27). O pagamento de uma conta a pagar gera uma despesa (RN19, HU24). */
@Entity
@Table(name = "despesa")
public class Despesa extends Lancamento {

	protected Despesa() {
	}

	/** A despesa do pagamento de uma conta a pagar (RN19). */
	public static Despesa doPagamento(ContaPagar conta, Pagamento pagamento) {
		return new Despesa(conta, pagamento);
	}

	private Despesa(Conta conta, Pagamento pagamento) {
		super(conta, pagamento);
	}

}
