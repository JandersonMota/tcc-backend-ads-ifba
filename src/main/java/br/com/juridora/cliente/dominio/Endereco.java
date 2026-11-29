package br.com.juridora.cliente.dominio;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Endereço do cliente, todo opcional. Gravado em colunas ({@code endereco_*}) e não em JSONB,
 * para dar para filtrar por cidade e UF depois sem mudar o modelo. O CEP fica só com os
 * 8 dígitos e a UF em maiúsculas.
 */
@Embeddable
public class Endereco {

	public static final int TAMANHO_LOGRADOURO = 200;
	public static final int TAMANHO_NUMERO = 20;
	public static final int TAMANHO_COMPLEMENTO = 100;
	public static final int TAMANHO_BAIRRO = 100;
	public static final int TAMANHO_CIDADE = 100;

	private static final Pattern CEP = Pattern.compile("\\d{8}");
	private static final Set<String> UFS = Set.of("AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA", "MT",
			"MS", "MG", "PA", "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO");

	@Column(name = "endereco_cep", length = 8)
	private String cep;

	@Column(name = "endereco_logradouro", length = TAMANHO_LOGRADOURO)
	private String logradouro;

	@Column(name = "endereco_numero", length = TAMANHO_NUMERO)
	private String numero;

	@Column(name = "endereco_complemento", length = TAMANHO_COMPLEMENTO)
	private String complemento;

	@Column(name = "endereco_bairro", length = TAMANHO_BAIRRO)
	private String bairro;

	@Column(name = "endereco_cidade", length = TAMANHO_CIDADE)
	private String cidade;

	@Column(name = "endereco_uf", length = 2)
	private String uf;

	protected Endereco() {
	}

	/**
	 * Endereço com os campos informados; vazios viram {@code null}.
	 *
	 * @throws ValidacaoException se o CEP não tiver 8 dígitos, a UF não existir ou um campo passar do tamanho
	 */
	public Endereco(String cep, String logradouro, String numero, String complemento, String bairro, String cidade,
			String uf) {
		this.cep = cepValido(cep);
		this.logradouro = texto(logradouro, TAMANHO_LOGRADOURO, "logradouro");
		this.numero = texto(numero, TAMANHO_NUMERO, "número");
		this.complemento = texto(complemento, TAMANHO_COMPLEMENTO, "complemento");
		this.bairro = texto(bairro, TAMANHO_BAIRRO, "bairro");
		this.cidade = texto(cidade, TAMANHO_CIDADE, "cidade");
		this.uf = ufValida(uf);
	}

	/** Se nenhum campo foi informado (o Hibernate também carrega {@code null} nesse caso). */
	public boolean vazio() {
		return cep == null && logradouro == null && numero == null && complemento == null && bairro == null
				&& cidade == null && uf == null;
	}

	private static String cepValido(String cep) {
		if (cep == null || cep.isBlank()) {
			return null;
		}
		String digitos = cep.replaceAll("[.\\-\\s]", "");
		if (!CEP.matcher(digitos).matches()) {
			throw new ValidacaoException("O CEP deve ter 8 dígitos.");
		}
		return digitos;
	}

	private static String ufValida(String uf) {
		if (uf == null || uf.isBlank()) {
			return null;
		}
		String sigla = uf.strip().toUpperCase(Locale.ROOT);
		if (!UFS.contains(sigla)) {
			throw new ValidacaoException("UF inválida.");
		}
		return sigla;
	}

	private static String texto(String valor, int tamanho, String campo) {
		if (valor == null || valor.isBlank()) {
			return null;
		}
		String limpo = valor.strip();
		if (limpo.length() > tamanho) {
			throw new ValidacaoException("O campo " + campo + " deve ter até " + tamanho + " caracteres.");
		}
		return limpo;
	}

	public String getCep() {
		return cep;
	}

	public String getLogradouro() {
		return logradouro;
	}

	public String getNumero() {
		return numero;
	}

	public String getComplemento() {
		return complemento;
	}

	public String getBairro() {
		return bairro;
	}

	public String getCidade() {
		return cidade;
	}

	public String getUf() {
		return uf;
	}

}
