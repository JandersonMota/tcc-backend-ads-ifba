package br.com.juridora.processo.dominio.modelo;

import java.math.BigInteger;
import java.util.List;
import java.util.regex.Pattern;

import br.com.juridora.compartilhado.excecao.ValidacaoException;

/**
 * Número único do processo (RN11, Resolução CNJ 65/2008): {@code NNNNNNN-DD.AAAA.J.TR.OOOO}.
 * <ul>
 *   <li>{@code NNNNNNN}: sequencial na unidade de origem, no ano;</li>
 *   <li>{@code DD}: dígito verificador, módulo 97 (ISO 7064 MOD 97-10);</li>
 *   <li>{@code AAAA}: ano do ajuizamento;</li>
 *   <li>{@code J}: segmento do Judiciário; {@code TR}: tribunal; {@code OOOO}: unidade de origem.</li>
 * </ul>
 * Aceita a entrada com ou sem pontuação e guarda só os 20 dígitos. O tribunal ({@link #tribunal()})
 * sai de {@code J} e {@code TR}: combinação que não existe é recusada.
 *
 * @param valor os 20 dígitos, na ordem do número formatado
 */
public record NumeroCnj(String valor) {

	public static final int DIGITOS = 20;

	private static final Pattern VINTE_DIGITOS = Pattern.compile("\\d{20}");

	private static final BigInteger NOVENTA_E_SETE = BigInteger.valueOf(97);

	/** UFs na ordem dos códigos {@code TR} da Justiça Estadual e da Eleitoral (01 = AC ... 27 = TO). */
	private static final List<String> UFS = List.of("AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA",
			"MT", "MS", "MG", "PA", "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SE", "SP", "TO");

	public NumeroCnj {
		if (valor == null || !VINTE_DIGITOS.matcher(valor).matches()) {
			throw new ValidacaoException("O número CNJ deve ter 20 dígitos (NNNNNNN-DD.AAAA.J.TR.OOOO).");
		}
		if (!digitoVerificador(valor).equals(valor.substring(7, 9))) {
			throw new ValidacaoException("Número CNJ inválido: o dígito verificador não confere.");
		}
		if (siglaDoTribunal(valor.charAt(13), Integer.parseInt(valor.substring(14, 16))) == null) {
			throw new ValidacaoException("Número CNJ inválido: segmento da Justiça ou tribunal inexistente.");
		}
	}

	/**
	 * Número informado com ou sem a pontuação do formato.
	 *
	 * @throws ValidacaoException se estiver vazio, fora do formato ou com dígito ou tribunal inválidos
	 */
	public static NumeroCnj de(String numero) {
		if (numero == null || numero.isBlank()) {
			throw new ValidacaoException("O número CNJ é obrigatório.");
		}
		String digitos = semPontuacao(numero);
		if (!VINTE_DIGITOS.matcher(digitos).matches()) {
			throw new ValidacaoException("O número CNJ deve ter 20 dígitos (NNNNNNN-DD.AAAA.J.TR.OOOO).");
		}
		return new NumeroCnj(digitos);
	}

	/** Tira a pontuação do formato ({@code .}, {@code -}) e os espaços; usado também na busca. */
	public static String semPontuacao(String numero) {
		return numero.replaceAll("[.\\-\\s]", "");
	}

	/** {@code NNNNNNN-DD.AAAA.J.TR.OOOO}. */
	public String formatado() {
		return valor.substring(0, 7) + "-" + valor.substring(7, 9) + "." + valor.substring(9, 13) + "."
				+ valor.charAt(13) + "." + valor.substring(14, 16) + "." + valor.substring(16);
	}

	/** Ano do ajuizamento ({@code AAAA}). */
	public int ano() {
		return Integer.parseInt(valor.substring(9, 13));
	}

	/** Sigla do tribunal identificado por {@code J.TR} (ex.: {@code TJBA}, {@code TRT5}, {@code TRF1}). */
	public String tribunal() {
		return siglaDoTribunal(valor.charAt(13), Integer.parseInt(valor.substring(14, 16)));
	}

	/** DD = 98 − (NNNNNNN AAAA J TR OOOO 00 mod 97), com dois dígitos. */
	private static String digitoVerificador(String digitos) {
		String semDigito = digitos.substring(0, 7) + digitos.substring(9) + "00";
		int resto = new BigInteger(semDigito).mod(NOVENTA_E_SETE).intValue();
		return String.format("%02d", 98 - resto);
	}

	/** Tabela da Resolução CNJ 65/2008; {@code null} se a combinação não existe. */
	private static String siglaDoTribunal(char segmento, int tr) {
		return switch (segmento) {
			case '1' -> tr == 0 ? "STF" : null;
			case '2' -> tr == 0 ? "CNJ" : null;
			case '3' -> tr == 0 ? "STJ" : null;
			case '4' -> tr == 90 ? "CJF" : entre(tr, 1, 6) ? "TRF" + tr : null;
			case '5' -> tr == 0 ? "TST" : tr == 90 ? "CSJT" : entre(tr, 1, 24) ? "TRT" + tr : null;
			case '6' -> tr == 0 ? "TSE" : entre(tr, 1, 27) ? "TRE-" + UFS.get(tr - 1) : null;
			case '7' -> tr == 0 ? "STM" : entre(tr, 1, 12) ? "CJM" + tr : null;
			case '8' -> !entre(tr, 1, 27) ? null : tr == 7 ? "TJDFT" : "TJ" + UFS.get(tr - 1);
			case '9' -> switch (tr) {
				case 13 -> "TJMMG";
				case 21 -> "TJMRS";
				case 26 -> "TJMSP";
				default -> null;
			};
			default -> null;
		};
	}

	private static boolean entre(int valor, int minimo, int maximo) {
		return valor >= minimo && valor <= maximo;
	}

	@Override
	public String toString() {
		return formatado();
	}

}
