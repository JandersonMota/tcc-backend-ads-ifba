package br.com.juridora.cliente.dominio;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Cliente do escritório (HU13, RF11): pessoa física ou jurídica que o escritório atende.
 * <p>
 * O documento (CPF ou CNPJ) é válido para o tipo e único no escritório (RN10). Cliente
 * desativado sai da lista padrão, mas continua consultável, editável e contando no limite do
 * plano (RN09); só a exclusão libera vaga. A qualificação civil (nacionalidade,
 * estado civil e profissão) é só de pessoa física. O cliente tem de 1 a
 * {@value #MAXIMO_TELEFONES} telefones; o primeiro é o principal.
 */
@Entity
@Table(name = "cliente")
public class Cliente extends EntidadeTenant {

	public static final int TAMANHO_MAXIMO_NOME = 200;
	public static final int TAMANHO_MAXIMO_EMAIL = 254;
	public static final int MAXIMO_TELEFONES = 5;

	private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
	/** Também é a mensagem da validação da requisição. */
	public static final String TELEFONE_OBRIGATORIO = "Informe ao menos um telefone.";

	private static final Pattern TELEFONE =Pattern.compile("\\d{10,13}");

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 2)
	private TipoCliente tipo;

	@Column(nullable = false, length = TAMANHO_MAXIMO_NOME)
	private String nome;

	@Column(nullable = false, length = Documento.TAMANHO_CNPJ)
	private String documento;

	@Embedded
	private QualificacaoCivil qualificacao;

	@Column(length = TAMANHO_MAXIMO_EMAIL)
	private String email;

	/** Só os dígitos, na ordem informada; gravado como array no PostgreSQL. */
	@JdbcTypeCode(SqlTypes.ARRAY)
	@Column(name = "telefones", nullable = false)
	private List<String> telefones = new ArrayList<>();

	@Embedded
	private Endereco endereco;

	@Column(nullable = false)
	private boolean ativo;

	protected Cliente() {
	}

	/**
	 * Cliente novo, já ativo.
	 *
	 * @param qualificacao {@code null} ou vazia para cliente sem qualificação; só para PF
	 * @param telefones    ao menos um; os vazios são ignorados
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public Cliente(TipoCliente tipo, String nome, String documento, QualificacaoCivil qualificacao, String email,
			List<String> telefones, Endereco endereco) {
		preencher(tipo, nome, documento, qualificacao, email, telefones, endereco);
		this.ativo = true;
	}

	/**
	 * Substitui os dados cadastrais, inclusive o tipo (para corrigir um cadastro errado). O
	 * documento novo precisa continuar único no escritório; quem confere é o banco.
	 *
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public void alterar(TipoCliente tipo, String nome, String documento, QualificacaoCivil qualificacao,
			String email, List<String> telefones, Endereco endereco) {
		preencher(tipo, nome, documento, qualificacao, email, telefones, endereco);
	}

	/**
	 * Desativa o cliente: some da lista padrão, mas continua contando no limite do plano (RN09).
	 *
	 * @return {@code true} se estava ativo
	 */
	public boolean desativar() {
		boolean estavaAtivo = ativo;
		ativo = false;
		return estavaAtivo;
	}

	/**
	 * Volta o cliente para os ativos.
	 *
	 * @return {@code true} se estava desativado
	 */
	public boolean reativar() {
		boolean estavaDesativado = !ativo;
		ativo = true;
		return estavaDesativado;
	}

	private void preencher(TipoCliente tipo, String nome, String documento, QualificacaoCivil qualificacao,
			String email, List<String> telefones, Endereco endereco) {
		if (tipo == null) {
			throw new ValidacaoException("O tipo do cliente é obrigatório (PF ou PJ).");
		}
		this.tipo = tipo;
		this.nome = nomeValido(nome);
		this.documento = Documento.de(tipo, documento).valor();
		this.qualificacao = qualificacaoValida(tipo, qualificacao);
		this.email = emailValido(email);
		this.telefones = telefonesValidos(telefones);
		this.endereco = endereco == null || endereco.vazio() ? null : endereco;
	}

	private static String nomeValido(String nome) {
		if (nome == null || nome.isBlank()) {
			throw new ValidacaoException("O nome é obrigatório.");
		}
		String limpo = nome.strip();
		if (limpo.length() > TAMANHO_MAXIMO_NOME) {
			throw new ValidacaoException("O nome deve ter até " + TAMANHO_MAXIMO_NOME + " caracteres.");
		}
		return limpo;
	}

	private static QualificacaoCivil qualificacaoValida(TipoCliente tipo, QualificacaoCivil qualificacao) {
		if (qualificacao == null || qualificacao.vazia()) {
			return null;
		}
		if (tipo != TipoCliente.PF) {
			throw new ValidacaoException("Nacionalidade, estado civil e profissão são só de pessoa física.");
		}
		return qualificacao;
	}

	private static String emailValido(String email) {
		if (email == null || email.isBlank()) {
			return null;
		}
		String limpo = email.strip().toLowerCase(Locale.ROOT);
		if (limpo.length() > TAMANHO_MAXIMO_EMAIL || !EMAIL.matcher(limpo).matches()) {
			throw new ValidacaoException("O e-mail é inválido.");
		}
		return limpo;
	}

	/** Sem os vazios e os repetidos, na ordem informada; de 1 a {@value #MAXIMO_TELEFONES}. */
	private static List<String> telefonesValidos(List<String> telefones) {
		Set<String> validos = new LinkedHashSet<>();
		if (telefones != null) {
			for (String telefone : telefones) {
				if (telefone != null && !telefone.isBlank()) {
					validos.add(telefoneValido(telefone));
				}
			}
		}
		if (validos.isEmpty()) {
			throw new ValidacaoException(TELEFONE_OBRIGATORIO);
		}
		if (validos.size() > MAXIMO_TELEFONES) {
			throw new ValidacaoException("O cliente pode ter até " + MAXIMO_TELEFONES + " telefones.");
		}
		return new ArrayList<>(validos);
	}

	/** Só os dígitos, com DDD (e DDI, se houver): 10 a 13 dígitos. */
	private static String telefoneValido(String telefone) {
		String digitos = telefone.replaceAll("[\\s().+\\-]", "");
		if (!TELEFONE.matcher(digitos).matches()) {
			throw new ValidacaoException("Cada telefone deve ter DDD e de 10 a 13 dígitos.");
		}
		return digitos;
	}

	public TipoCliente getTipo() {
		return tipo;
	}

	public String getNome() {
		return nome;
	}

	public String getDocumento() {
		return documento;
	}

	/** Qualificação civil, ou {@code null} se nenhum campo foi informado (sempre para PJ). */
	public QualificacaoCivil getQualificacao() {
		return qualificacao;
	}

	public String getEmail() {
		return email;
	}

	/** Telefones na ordem informada (o primeiro é o principal); vazia se nenhum. */
	public List<String> getTelefones() {
		return List.copyOf(telefones);
	}

	/** Endereço, ou {@code null} se nenhum campo foi informado. */
	public Endereco getEndereco() {
		return endereco;
	}

	public boolean isAtivo() {
		return ativo;
	}

	@Override
	public String toString() {
		return "Cliente[id=" + getId() + ", tipo=" + tipo + "]";
	}

}
