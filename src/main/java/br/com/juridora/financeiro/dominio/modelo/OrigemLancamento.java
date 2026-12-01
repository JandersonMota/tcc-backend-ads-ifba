package br.com.juridora.financeiro.dominio.modelo;

/** De onde veio a receita ou a despesa: lançada à mão (HU25) ou gerada por um pagamento de conta (RN19). */
public enum OrigemLancamento {

	AVULSA,
	PAGAMENTO;

	public static OrigemLancamento de(Lancamento lancamento) {
		return lancamento.avulso() ? AVULSA : PAGAMENTO;
	}

}
