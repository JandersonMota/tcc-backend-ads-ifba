package br.com.juridora.financeiro.dominio.modelo;

/**
 * Status de uma conta a receber ou a pagar (RN18). Só {@code ABERTA}, {@code PAGA} e
 * {@code CANCELADA} são gravados; {@code ATRASADA} é a conta aberta com o vencimento passado,
 * calculada na leitura ({@link Conta#situacao}), para não depender de uma rotina noturna.
 */
public enum StatusConta {

	ABERTA,
	ATRASADA,
	PAGA,
	CANCELADA

}
