package br.com.juridora.cliente.dominio;

import java.util.Objects;

import br.com.juridora.compartilhado.dominio.CpfCnpj;
import br.com.juridora.compartilhado.excecao.ValidacaoException;

/**
 * CPF ou CNPJ do cliente (RN10), guardado sem máscara: 11 dígitos (CPF) ou 14 caracteres
 * (CNPJ). Aceita a entrada com ou sem pontuação ({@code 123.456.789-09},
 * {@code 12.ABC.345/01DE-35}).
 * <p>
 * O cálculo dos dígitos, inclusive do CNPJ alfanumérico (IN RFB 2.229/2024), fica em
 * {@link CpfCnpj}, compartilhado com as partes do processo (HU15).
 */
public record Documento(String valor) {

	public static final int TAMANHO_CPF = CpfCnpj.TAMANHO_CPF;
	public static final int TAMANHO_CNPJ = CpfCnpj.TAMANHO_CNPJ;

	public Documento {
		Objects.requireNonNull(valor, "valor é obrigatório");
	}

	/**
	 * Documento validado para o tipo do cliente.
	 *
	 * @throws ValidacaoException se estiver vazio ou não for um CPF (PF) ou CNPJ (PJ) válido
	 */
	public static Documento de(TipoCliente tipo, String informado) {
		Objects.requireNonNull(tipo, "tipo é obrigatório");
		if (informado == null || informado.isBlank()) {
			throw new ValidacaoException("O documento é obrigatório.");
		}
		String valor = semPontuacao(informado);
		return switch (tipo) {
			case PF -> {
				if (!cpfValido(valor)) {
					throw new ValidacaoException("CPF inválido.");
				}
				yield new Documento(valor);
			}
			case PJ -> {
				if (!cnpjValido(valor)) {
					throw new ValidacaoException("CNPJ inválido.");
				}
				yield new Documento(valor);
			}
		};
	}

	/** O texto sem pontuação e em maiúsculas, como fica gravado (também usado na busca). */
	public static String semPontuacao(String texto) {
		return CpfCnpj.semPontuacao(texto);
	}

	static boolean cpfValido(String cpf) {
		return CpfCnpj.cpfValido(cpf);
	}

	static boolean cnpjValido(String cnpj) {
		return CpfCnpj.cnpjValido(cnpj);
	}

}
