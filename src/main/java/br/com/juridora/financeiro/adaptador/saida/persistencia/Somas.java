package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.juridora.financeiro.dominio.modelo.Dinheiro;

/** Monta os mapas dos relatórios (HU32) a partir das linhas {@code [chave, soma]} dos {@code group by}. */
final class Somas {

	private Somas() {
	}

	/** A chave pode ser nula (sem categoria ou sem centro de custo). */
	@SuppressWarnings("unchecked")
	static <K> Map<K, Dinheiro> porChave(List<Object[]> linhas) {
		Map<K, Dinheiro> somas = new HashMap<>();
		for (Object[] linha : linhas) {
			somas.merge((K) linha[0], valor(linha[1]), Dinheiro::somar);
		}
		return somas;
	}

	/** Os valores menos os pagos de mesma chave (o que falta pagar das contas). */
	static <K> Map<K, Dinheiro> menos(Map<K, Dinheiro> valores, Map<K, Dinheiro> pagos) {
		Map<K, Dinheiro> resto = new HashMap<>(valores);
		pagos.forEach((chave, pago) -> resto.merge(chave, Dinheiro.ZERO.subtrair(pago), Dinheiro::somar));
		return resto;
	}

	static Dinheiro valor(Object numero) {
		return numero == null ? Dinheiro.ZERO : new Dinheiro(new BigDecimal(numero.toString()));
	}

}
