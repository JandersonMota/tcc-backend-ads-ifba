package br.com.juridora.compartilhado.dominio;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Validação de CPF e CNPJ, usada pelo cliente (RN10, HU13) e pelas partes do processo (HU15).
 * Os valores ficam sem máscara: 11 dígitos (CPF) ou 14 caracteres (CNPJ).
 * <p>
 * O CNPJ segue o formato alfanumérico da Receita Federal (IN RFB 2.229/2024, em vigor desde
 * julho de 2026): os 12 primeiros caracteres são letras maiúsculas ou dígitos, e os dois
 * últimos, dígitos verificadores. O cálculo é o mesmo módulo 11 do CNPJ numérico, com cada
 * caractere valendo o seu código ASCII menos 48; por isso o CNPJ só numérico continua válido.
 */
public final class CpfCnpj {

	public static final int TAMANHO_CPF = 11;
	public static final int TAMANHO_CNPJ = 14;

	private static final Pattern PONTUACAO = Pattern.compile("[.\\-/\\s]");
	private static final Pattern CPF = Pattern.compile("\\d{11}");
	private static final Pattern CNPJ = Pattern.compile("[0-9A-Z]{12}\\d{2}");

	private CpfCnpj() {
	}

	/** O texto sem pontuação e em maiúsculas, como fica gravado (também usado na busca). */
	public static String semPontuacao(String texto) {
		return PONTUACAO.matcher(texto).replaceAll("").toUpperCase(Locale.ROOT);
	}

	/** {@code true} se for um CPF válido, já sem pontuação. */
	public static boolean cpfValido(String cpf) {
		if (cpf == null || !CPF.matcher(cpf).matches() || todosIguais(cpf)) {
			return false;
		}
		return digitoCpf(cpf, 9, 10) == cpf.charAt(9) - '0' && digitoCpf(cpf, 10, 11) == cpf.charAt(10) - '0';
	}

	/** {@code true} se for um CNPJ válido (numérico ou alfanumérico), já sem pontuação. */
	public static boolean cnpjValido(String cnpj) {
		if (cnpj == null || !CNPJ.matcher(cnpj).matches() || todosIguais(cnpj)) {
			return false;
		}
		return digitoCnpj(cnpj, 12) == cnpj.charAt(12) - '0' && digitoCnpj(cnpj, 13) == cnpj.charAt(13) - '0';
	}

	/** Dígito do CPF: pesos decrescentes a partir de {@code pesoInicial} sobre os {@code tamanho} primeiros. */
	private static int digitoCpf(String cpf, int tamanho, int pesoInicial) {
		int soma = 0;
		for (int i = 0; i < tamanho; i++) {
			soma += (cpf.charAt(i) - '0') * (pesoInicial - i);
		}
		int resto = soma % 11;
		return resto < 2 ? 0 : 11 - resto;
	}

	/** Dígito do CNPJ: pesos de 2 a 9, repetidos da direita para a esquerda; caractere vale ASCII − 48. */
	private static int digitoCnpj(String cnpj, int tamanho) {
		int soma = 0;
		int peso = 2;
		for (int i = tamanho - 1; i >= 0; i--) {
			soma += (cnpj.charAt(i) - '0') * peso;
			peso = peso == 9 ? 2 : peso + 1;
		}
		int resto = soma % 11;
		return resto < 2 ? 0 : 11 - resto;
	}

	private static boolean todosIguais(String texto) {
		return texto.chars().allMatch(caractere -> caractere == texto.charAt(0));
	}

}
