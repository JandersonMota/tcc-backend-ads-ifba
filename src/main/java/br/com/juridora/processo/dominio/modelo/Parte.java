package br.com.juridora.processo.dominio.modelo;

import java.util.Objects;

import br.com.juridora.compartilhado.dominio.CpfCnpj;
import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Parte do processo (HU15, RF14): autor (polo ativo), réu (polo passivo) ou terceiro, cliente do
 * escritório ou não. Entidade do agregado {@link Processo}: só muda por ele.
 * <p>
 * Nome, tipo de pessoa e polo são obrigatórios. O documento é opcional, porque nem sempre se
 * conhece o da parte contrária; quando vem, é um CPF (PF) ou CNPJ (PJ) válido, guardado sem
 * pontuação, e não se repete no mesmo processo.
 */
@Entity
@Table(name = "parte")
public class Parte extends EntidadeTenant {

	public static final int TAMANHO_NOME = 200;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "processo_id", nullable = false, updatable = false)
	private Processo processo;

	@Column(nullable = false, length = TAMANHO_NOME)
	private String nome;

	@Enumerated(EnumType.STRING)
	@Column(name = "tipo_pessoa", nullable = false, length = 2)
	private TipoPessoa tipoPessoa;

	@Column(length = CpfCnpj.TAMANHO_CNPJ)
	private String documento;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private Polo polo;

	protected Parte() {
	}

	Parte(Processo processo, String nome, TipoPessoa tipoPessoa, String documento, Polo polo) {
		this.processo = Objects.requireNonNull(processo, "processo é obrigatório");
		preencher(nome, tipoPessoa, documento, polo);
	}

	/** @return {@code true} se algum dado mudou */
	boolean alterar(String nome, TipoPessoa tipoPessoa, String documento, Polo polo) {
		String nomeAnterior = this.nome;
		TipoPessoa tipoAnterior = this.tipoPessoa;
		String documentoAnterior = this.documento;
		Polo poloAnterior = this.polo;
		preencher(nome, tipoPessoa, documento, polo);
		return !Objects.equals(nomeAnterior, this.nome) || tipoAnterior != this.tipoPessoa
				|| !Objects.equals(documentoAnterior, this.documento) || poloAnterior != this.polo;
	}

	/** O documento como fica gravado (sem pontuação), validado para o tipo; {@code null} se vazio. */
	static String documentoValido(TipoPessoa tipoPessoa, String documento) {
		if (documento == null || documento.isBlank()) {
			return null;
		}
		String valor = CpfCnpj.semPontuacao(documento);
		boolean valido = tipoPessoa == TipoPessoa.PF ? CpfCnpj.cpfValido(valor) : CpfCnpj.cnpjValido(valor);
		if (!valido) {
			throw new ValidacaoException(tipoPessoa == TipoPessoa.PF ? "CPF da parte inválido." : "CNPJ da parte inválido.");
		}
		return valor;
	}

	private void preencher(String nome, TipoPessoa tipoPessoa, String documento, Polo polo) {
		if (nome == null || nome.isBlank()) {
			throw new ValidacaoException("O nome da parte é obrigatório.");
		}
		String limpo = nome.strip();
		if (limpo.length() > TAMANHO_NOME) {
			throw new ValidacaoException("O nome da parte deve ter até " + TAMANHO_NOME + " caracteres.");
		}
		if (tipoPessoa == null) {
			throw new ValidacaoException("O tipo de pessoa da parte é obrigatório (PF ou PJ).");
		}
		if (polo == null) {
			throw new ValidacaoException("O polo da parte é obrigatório (ATIVO, PASSIVO ou TERCEIRO).");
		}
		this.documento = documentoValido(tipoPessoa, documento);
		this.nome = limpo;
		this.tipoPessoa = tipoPessoa;
		this.polo = polo;
	}

	public String getNome() {
		return nome;
	}

	public TipoPessoa getTipoPessoa() {
		return tipoPessoa;
	}

	public String getDocumento() {
		return documento;
	}

	public Polo getPolo() {
		return polo;
	}

	@Override
	public String toString() {
		return "Parte[id=" + getId() + ", polo=" + polo + "]";
	}

}
