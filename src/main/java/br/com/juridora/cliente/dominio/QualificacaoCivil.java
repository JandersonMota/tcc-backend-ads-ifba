package br.com.juridora.cliente.dominio;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/**
 * Qualificação do cliente pessoa física nas peças (CPC, art. 319, II): nacionalidade, estado
 * civil e profissão, todos opcionais. Não se aplica a pessoa jurídica; quem confere é o
 * {@link Cliente}.
 */
@Embeddable
public class QualificacaoCivil {

	public static final int TAMANHO_NACIONALIDADE = 60;
	public static final int TAMANHO_PROFISSAO = 100;

	@Column(name = "nacionalidade", length = TAMANHO_NACIONALIDADE)
	private String nacionalidade;

	@Enumerated(EnumType.STRING)
	@Column(name = "estado_civil", length = 20)
	private EstadoCivil estadoCivil;

	@Column(name = "profissao", length = TAMANHO_PROFISSAO)
	private String profissao;

	protected QualificacaoCivil() {
	}

	/**
	 * Qualificação com os campos informados; textos vazios viram {@code null}.
	 *
	 * @throws ValidacaoException se um campo passar do tamanho
	 */
	public QualificacaoCivil(String nacionalidade, EstadoCivil estadoCivil, String profissao) {
		this.nacionalidade = texto(nacionalidade, TAMANHO_NACIONALIDADE, "A nacionalidade");
		this.estadoCivil = estadoCivil;
		this.profissao = texto(profissao, TAMANHO_PROFISSAO, "A profissão");
	}

	/** Se nenhum campo foi informado (o Hibernate também carrega {@code null} nesse caso). */
	public boolean vazia() {
		return nacionalidade == null && estadoCivil == null && profissao == null;
	}

	private static String texto(String valor, int tamanho, String campo) {
		if (valor == null || valor.isBlank()) {
			return null;
		}
		String limpo = valor.strip();
		if (limpo.length() > tamanho) {
			throw new ValidacaoException(campo + " deve ter até " + tamanho + " caracteres.");
		}
		return limpo;
	}

	public String getNacionalidade() {
		return nacionalidade;
	}

	public EstadoCivil getEstadoCivil() {
		return estadoCivil;
	}

	public String getProfissao() {
		return profissao;
	}

}
