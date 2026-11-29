package br.com.juridora.processo.dominio.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * Processo judicial acompanhado pelo escritório (HU14, RF12). Agregado do módulo processo:
 * clientes, partes e advogados (HU15) e movimentações (HU16) entram nele depois.
 * <p>
 * O número CNJ é válido (RN11) e único no escritório; o tribunal sai do número. Comarca, vara,
 * classe, assunto, valor da causa e data de distribuição são opcionais, para cadastrar só com o
 * número e completar depois. Todo processo conta no limite do plano, qualquer que seja o status
 * (RN09): só a exclusão libera vaga.
 */
@Entity
@Table(name = "processo")
public class Processo extends EntidadeTenant {

	public static final int TAMANHO_COMARCA = 100;
	public static final int TAMANHO_VARA = 150;
	public static final int TAMANHO_CLASSE = 150;
	public static final int TAMANHO_ASSUNTO = 200;

	/** Até R$ 9.999.999.999.999,99 ({@code NUMERIC(15, 2)}). */
	public static final BigDecimal VALOR_MAXIMO_CAUSA = new BigDecimal("9999999999999.99");

	@Column(name = "numero_cnj", nullable = false, length = NumeroCnj.DIGITOS)
	private String numeroCnj;

	/** Sigla derivada do número (J.TR), gravada para filtrar e ordenar. */
	@Column(nullable = false, length = 10)
	private String tribunal;

	@Column(length = TAMANHO_COMARCA)
	private String comarca;

	@Column(length = TAMANHO_VARA)
	private String vara;

	@Column(length = TAMANHO_CLASSE)
	private String classe;

	@Column(length = TAMANHO_ASSUNTO)
	private String assunto;

	@Column(name = "valor_causa", precision = 15, scale = 2)
	private BigDecimal valorCausa;

	@Column(name = "data_distribuicao")
	private LocalDate dataDistribuicao;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private StatusProcesso status;

	protected Processo() {
	}

	/**
	 * Processo novo, ativo.
	 *
	 * @param hoje data atual, para recusar datas no futuro
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public Processo(NumeroCnj numero, String comarca, String vara, String classe, String assunto,
			BigDecimal valorCausa, LocalDate dataDistribuicao, LocalDate hoje) {
		preencher(numero, comarca, vara, classe, assunto, valorCausa, dataDistribuicao, hoje);
		this.status = StatusProcesso.ATIVO;
	}

	/**
	 * Substitui os dados do processo, inclusive o número (para corrigir um cadastro errado). O
	 * número novo precisa continuar único no escritório; quem confere é o banco. O status não muda.
	 *
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public void alterar(NumeroCnj numero, String comarca, String vara, String classe, String assunto,
			BigDecimal valorCausa, LocalDate dataDistribuicao, LocalDate hoje) {
		preencher(numero, comarca, vara, classe, assunto, valorCausa, dataDistribuicao, hoje);
	}

	/**
	 * Muda o status (ativo, suspenso ou desativado); qualquer transição é permitida, inclusive
	 * reativar um desativado. Não mexe no limite do plano.
	 *
	 * @return {@code true} se o status mudou
	 */
	public boolean mudarStatus(StatusProcesso novo) {
		if (novo == null) {
			throw new ValidacaoException("O status é obrigatório (ATIVO, SUSPENSO ou DESATIVADO).");
		}
		boolean mudou = status != novo;
		status = novo;
		return mudou;
	}

	private void preencher(NumeroCnj numero, String comarca, String vara, String classe, String assunto,
			BigDecimal valorCausa, LocalDate dataDistribuicao, LocalDate hoje) {
		if (numero == null) {
			throw new ValidacaoException("O número CNJ é obrigatório.");
		}
		if (numero.ano() > hoje.getYear()) {
			throw new ValidacaoException("Número CNJ inválido: o ano do ajuizamento está no futuro.");
		}
		this.numeroCnj = numero.valor();
		this.tribunal = numero.tribunal();
		this.comarca = texto(comarca, TAMANHO_COMARCA, "A comarca");
		this.vara = texto(vara, TAMANHO_VARA, "A vara");
		this.classe = texto(classe, TAMANHO_CLASSE, "A classe");
		this.assunto = texto(assunto, TAMANHO_ASSUNTO, "O assunto");
		this.valorCausa = valorValido(valorCausa);
		this.dataDistribuicao = dataValida(dataDistribuicao, numero, hoje);
	}

	private static BigDecimal valorValido(BigDecimal valor) {
		if (valor == null) {
			return null;
		}
		if (valor.signum() < 0) {
			throw new ValidacaoException("O valor da causa não pode ser negativo.");
		}
		if (valor.stripTrailingZeros().scale() > 2) {
			throw new ValidacaoException("O valor da causa deve ter no máximo 2 casas decimais.");
		}
		if (valor.compareTo(VALOR_MAXIMO_CAUSA) > 0) {
			throw new ValidacaoException("O valor da causa passa do máximo permitido.");
		}
		return valor.setScale(2);
	}

	/** A distribuição não fica no futuro nem antes do ano do ajuizamento (AAAA do número). */
	private static LocalDate dataValida(LocalDate data, NumeroCnj numero, LocalDate hoje) {
		if (data == null) {
			return null;
		}
		if (data.isAfter(hoje)) {
			throw new ValidacaoException("A data de distribuição não pode estar no futuro.");
		}
		if (data.getYear() < numero.ano()) {
			throw new ValidacaoException("A data de distribuição não pode ser anterior ao ano do número CNJ.");
		}
		return data;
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

	public NumeroCnj getNumeroCnj() {
		return new NumeroCnj(numeroCnj);
	}

	public String getTribunal() {
		return tribunal;
	}

	public String getComarca() {
		return comarca;
	}

	public String getVara() {
		return vara;
	}

	public String getClasse() {
		return classe;
	}

	public String getAssunto() {
		return assunto;
	}

	public BigDecimal getValorCausa() {
		return valorCausa;
	}

	public LocalDate getDataDistribuicao() {
		return dataDistribuicao;
	}

	public StatusProcesso getStatus() {
		return status;
	}

	@Override
	public String toString() {
		return "Processo[id=" + getId() + ", status=" + status + "]";
	}

}
