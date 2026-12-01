package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.math.BigDecimal;
import java.util.List;

import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.TotaisEmAberto;

/** Monta os {@link TotaisEmAberto} a partir das somas das contas e dos pagamentos delas (HU26). */
final class TotaisDeContas {

	private TotaisDeContas() {
	}

	/**
	 * @param abertas uma linha {@code [contas, valor, atrasadas, valor das atrasadas]}
	 * @param pagos   uma linha {@code [pago, pago das atrasadas]}
	 */
	static TotaisEmAberto de(List<Object[]> abertas, List<Object[]> pagos) {
		if (abertas.isEmpty()) {
			return TotaisEmAberto.NENHUM;
		}
		Object[] contas = abertas.getFirst();
		Object[] pago = pagos.isEmpty() ? new Object[] { null, null } : pagos.getFirst();
		return new TotaisEmAberto(quantidade(contas[0]), valor(contas[1]).subtrair(valor(pago[0])),
				quantidade(contas[2]), valor(contas[3]).subtrair(valor(pago[1])));
	}

	private static long quantidade(Object numero) {
		return numero == null ? 0 : ((Number) numero).longValue();
	}

	private static Dinheiro valor(Object numero) {
		return numero == null ? Dinheiro.ZERO : new Dinheiro(new BigDecimal(numero.toString()));
	}

}
