package br.com.juridora.financeiro.dominio.modelo;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Entrada no caixa (RF26). O recebimento de uma conta a receber gera uma receita (RN19, HU24). */
@Entity
@Table(name = "receita")
public class Receita extends Lancamento {

	protected Receita() {
	}

	/** A receita do recebimento de uma conta a receber (RN19). */
	public static Receita doRecebimento(ContaReceber conta, Pagamento pagamento) {
		return new Receita(conta, pagamento);
	}

	private Receita(Conta conta, Pagamento pagamento) {
		super(conta, pagamento);
	}

}
